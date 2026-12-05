import { Injectable, signal } from '@angular/core';
import { orbitEnv } from './env';

export interface SessionUser {
  id: string;
  name: string;
  email: string;
  role: string;
  mustChangePassword: boolean;
  companyName?: string;
  currency?: string;
  timeZone?: string;
}

@Injectable({ providedIn: 'root' })
export class SessionService {
  readonly user = signal<SessionUser | null>(null);
  private token = sessionStorage.getItem('co_token') ?? '';

  private loaded = false;

  signedIn(): boolean {
    return !!this.token;
  }

  async loginPassword(email: string, password: string): Promise<void> {
    const response = await fetch('/api/v1/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password }),
    });
    if (!response.ok) {
      throw new Error('Email or password is wrong.');
    }
    const body = await response.json();
    this.token = body.token;
    sessionStorage.setItem('co_token', this.token);
    this.loaded = false;
    if (!(await this.ensureUser())) {
      throw new Error('Sign-in could not be confirmed.');
    }
  }

  async startProvider(provider: 'google' | 'microsoft', intent: 'signin' | 'signup' = 'signin'): Promise<void> {
    const clientId = provider === 'google' ? orbitEnv.googleClientId : orbitEnv.microsoftClientId;
    if (!clientId) {
      throw new Error(provider === 'google' ? 'Gmail sign-in is not configured.' : 'Outlook sign-in is not configured.');
    }
    const verifier = random(64);
    const challenge = await sha256url(verifier);
    const state = random(16);
    sessionStorage.setItem('co_verifier', verifier);
    sessionStorage.setItem('co_state', state);
    sessionStorage.setItem('co_provider', provider);
    sessionStorage.setItem('co_intent', intent);
    const redirect = `${location.origin}/auth/callback`;
    const auth = provider === 'google'
      ? 'https://accounts.google.com/o/oauth2/v2/auth'
      : 'https://login.microsoftonline.com/consumers/oauth2/v2.0/authorize';
    const scope = provider === 'google' ? 'openid email profile' : 'openid email profile User.Read';
    const url = new URL(auth);
    url.searchParams.set('client_id', clientId);
    url.searchParams.set('response_type', 'code');
    url.searchParams.set('redirect_uri', redirect);
    url.searchParams.set('scope', scope);
    url.searchParams.set('code_challenge', challenge);
    url.searchParams.set('code_challenge_method', 'S256');
    url.searchParams.set('state', state);
    location.assign(url.toString());
  }

  async finishProvider(code: string, state: string): Promise<void> {
    if (state !== sessionStorage.getItem('co_state')) {
      throw new Error('Sign-in was interrupted.');
    }
    const provider = sessionStorage.getItem('co_provider') as 'google' | 'microsoft';
    const verifier = sessionStorage.getItem('co_verifier') ?? '';
    const clientId = provider === 'google' ? orbitEnv.googleClientId : orbitEnv.microsoftClientId;
    const tokenUrl = provider === 'google'
      ? 'https://oauth2.googleapis.com/token'
      : 'https://login.microsoftonline.com/consumers/oauth2/v2.0/token';
    const form = new URLSearchParams({
      client_id: clientId,
      grant_type: 'authorization_code',
      code,
      redirect_uri: `${location.origin}/auth/callback`,
      code_verifier: verifier,
    });
    const tokenResponse = await fetch(tokenUrl, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: form,
    });
    if (!tokenResponse.ok) {
      throw new Error('The identity provider rejected the sign-in.');
    }
    const tokenBody = await tokenResponse.json();
    const sessionResponse = await fetch(`${orbitEnv.authBase}/v1/session`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        app: 'campaignorbit',
        provider,
        id_token: tokenBody.id_token,
        device_label: navigator.userAgent.slice(0, 80),
      }),
    });
    if (!sessionResponse.ok) {
      throw new Error('The identity service refused the sign-in.');
    }
    const session = await sessionResponse.json();
    this.token = session.access_token;
    sessionStorage.setItem('co_token', this.token);
    sessionStorage.setItem('co_refresh', session.refresh_token);
    const signingUp = sessionStorage.getItem('co_intent') === 'signup';
    sessionStorage.removeItem('co_intent');
    this.loaded = false;
    if (signingUp) {
      const created = await this.send('/api/v1/auth/signup', { method: 'POST' });
      const createdBody = await created.json().catch(() => null);
      if (!created.ok || !createdBody?.id) {
        this.clear();
        throw new Error(createdBody?.message || 'Sign-up could not be completed.');
      }
      this.user.set(createdBody);
      this.loaded = true;
      return;
    }
    const me = await this.send('/api/v1/auth/me');
    if (!me.ok) {
      this.clear();
      throw new Error('No account for this email. Sign up first.');
    }
    const body = await me.json();
    if (!body?.id) {
      this.clear();
      throw new Error('No account for this email. Sign up first.');
    }
    this.user.set(body);
    this.loaded = true;
  }

  async ensureUser(): Promise<boolean> {
    if (!this.token) return false;
    if (this.loaded && this.user()?.id) return true;
    const response = await this.api('/api/v1/auth/me');
    if (!response.ok) {
      this.clear();
      return false;
    }
    const body = await response.json();
    if (!body?.id) {
      this.clear();
      return false;
    }
    this.user.set(body);
    this.loaded = true;
    return true;
  }

  async read<T>(path: string, init: RequestInit = {}): Promise<T> {
    const response = await this.api(path, init);
    const text = await response.text();
    let body: { message?: string; error?: string } | null = null;
    if (text) {
      try {
        body = JSON.parse(text);
      } catch {
        body = null;
      }
    }
    if (!response.ok) {
      throw new Error(body?.message || body?.error || 'The request failed.');
    }
    return body as T;
  }

  async api(path: string, init: RequestInit = {}): Promise<Response> {
    if (jwtNeedsRefresh(this.token)) {
      await this.refreshAccess();
    }
    let response = await this.send(path, init);
    if ((response.status === 401 || await anonymousForbidden(response)) && await this.refreshAccess()) {
      response = await this.send(path, init);
    }
    if (response.status === 401 || await anonymousForbidden(response)) {
      this.clear();
      if (!location.pathname.startsWith('/login') && !location.pathname.startsWith('/auth/')) {
        location.assign('/login');
      }
    }
    return response;
  }

  async logout(): Promise<void> {
    await this.api('/api/v1/auth/logout', { method: 'POST' });
    this.clear();
  }

  private refreshInFlight: Promise<boolean> | null = null;

  private send(path: string, init: RequestInit = {}): Promise<Response> {
    const headers = new Headers(init.headers);
    if (this.token) {
      headers.set('Authorization', `Bearer ${this.token}`);
    }
    if (init.body && !headers.has('Content-Type')) {
      headers.set('Content-Type', 'application/json');
    }
    return fetch(path, { ...init, headers });
  }

  private refreshAccess(): Promise<boolean> {
    const refresh = sessionStorage.getItem('co_refresh');
    if (!refresh) return Promise.resolve(false);
    if (!this.refreshInFlight) {
      this.refreshInFlight = this.exchangeRefresh(refresh).finally(() => {
        this.refreshInFlight = null;
      });
    }
    return this.refreshInFlight;
  }

  private async exchangeRefresh(refresh: string): Promise<boolean> {
    const response = await fetch(`${orbitEnv.authBase}/v1/session/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ app: 'campaignorbit', refresh_token: refresh }),
    });
    if (!response.ok) {
      sessionStorage.removeItem('co_refresh');
      return false;
    }
    const body = await response.json();
    if (!body?.access_token) return false;
    this.token = body.access_token;
    sessionStorage.setItem('co_token', this.token);
    if (body.refresh_token) sessionStorage.setItem('co_refresh', body.refresh_token);
    this.loaded = false;
    return true;
  }

  private clear(): void {
    this.token = '';
    this.loaded = false;
    sessionStorage.removeItem('co_token');
    sessionStorage.removeItem('co_refresh');
    this.user.set(null);
  }
}

function jwtNeedsRefresh(token: string): boolean {
  const exp = jwtExpiry(token);
  return exp != null && exp * 1000 - Date.now() < 60_000;
}

function jwtExpiry(token: string): number | null {
  const parts = token.split('.');
  if (parts.length !== 3) return null;
  try {
    let payload = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    while (payload.length % 4) payload += '=';
    const json = JSON.parse(atob(payload));
    return typeof json.exp === 'number' ? json.exp : null;
  } catch {
    return null;
  }
}

async function anonymousForbidden(response: Response): Promise<boolean> {
  if (response.status !== 403) return false;
  const text = await response.clone().text();
  return text.includes('"error":"Forbidden"') && !text.includes('"code"');
}

function random(bytes: number): string {
  const data = new Uint8Array(bytes);
  crypto.getRandomValues(data);
  return btoa(String.fromCharCode(...data)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

async function sha256url(value: string): Promise<string> {
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(value));
  return btoa(String.fromCharCode(...new Uint8Array(digest))).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}
