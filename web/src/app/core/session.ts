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

  constructor() {
    if (this.token) {
      void this.refreshMe();
    }
  }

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
    this.user.set(body.user);
  }

  async startProvider(provider: 'google' | 'microsoft'): Promise<void> {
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
      throw new Error('This email is not invited, or the identity service refused the sign-in.');
    }
    const session = await sessionResponse.json();
    this.token = session.access_token;
    sessionStorage.setItem('co_token', this.token);
    sessionStorage.setItem('co_refresh', session.refresh_token);
    await this.refreshMe();
  }

  async refreshMe(): Promise<void> {
    const response = await this.api('/api/v1/auth/me');
    this.user.set(await response.json());
  }

  async api(path: string, init: RequestInit = {}): Promise<Response> {
    const headers = new Headers(init.headers);
    if (this.token) {
      headers.set('Authorization', `Bearer ${this.token}`);
    }
    if (init.body && !headers.has('Content-Type')) {
      headers.set('Content-Type', 'application/json');
    }
    const response = await fetch(path, { ...init, headers });
    if (response.status === 401) {
      this.token = '';
      sessionStorage.removeItem('co_token');
      this.user.set(null);
    }
    return response;
  }

  async logout(): Promise<void> {
    await this.api('/api/v1/auth/logout', { method: 'POST' });
    this.token = '';
    sessionStorage.removeItem('co_token');
    this.user.set(null);
  }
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
