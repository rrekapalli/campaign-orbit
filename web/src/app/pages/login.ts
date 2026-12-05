import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { SessionService } from '../core/session';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  template: `
    <div class="auth-page">
      <section class="brand-panel">
        <span class="mark" aria-hidden="true">
          <svg viewBox="0 0 48 48"><circle cx="24" cy="24" r="16" fill="none" stroke="currentColor" stroke-width="2.4"/><path d="M24 8v32M10 24h28M14 14c6 4 14 4 20 0M14 34c6-4 14-4 20 0" fill="none" stroke="currentColor" stroke-width="2.2"/></svg>
        </span>
        <div class="brand-copy">
          <h1>Campaign Orbit</h1>
          <p>Plan. Assign. Share. Measure.</p>
        </div>
        <p class="brand-foot">Campaign Orbit © {{ year }}</p>
      </section>
      <section class="auth-stage">
        <div class="auth-card">
          <div class="card-mark">
            <span class="mark" aria-hidden="true">
              <svg viewBox="0 0 48 48"><circle cx="24" cy="24" r="16" fill="none" stroke="currentColor" stroke-width="2.4"/><path d="M24 8v32M10 24h28" fill="none" stroke="currentColor" stroke-width="2.2"/></svg>
            </span>
            <strong>Campaign Orbit</strong>
          </div>
          <div class="mode" role="tablist">
            <button type="button" role="tab" [class.on]="!signUp()" [attr.aria-selected]="!signUp()" (click)="signUp.set(false)">Sign in</button>
            <button type="button" role="tab" [class.on]="signUp()" [attr.aria-selected]="signUp()" (click)="signUp.set(true)">Sign up</button>
          </div>
          <h2>{{ signUp() ? 'Create your workspace' : 'Welcome back' }}</h2>
          <p class="subtitle">{{ signUp() ? 'Sign up with Gmail or Outlook. Your account is created on this first visit. There is no Campaign Orbit password.' : 'Sign in with Gmail or Outlook.' }}</p>
          @if (error()) {
            <p class="error" role="alert">{{ error() }}</p>
          }
          <button type="button" class="provider google" (click)="provider('google')" [disabled]="busy()">
            <svg viewBox="0 0 18 18" aria-hidden="true"><path fill="#4285F4" d="M17.6 9.2c0-.6-.1-1.2-.2-1.8H9v3.4h4.8a4.1 4.1 0 0 1-1.8 2.7v2.2h2.9c1.7-1.6 2.7-3.9 2.7-6.5z"/><path fill="#34A853" d="M9 18c2.4 0 4.5-.8 6-2.2l-2.9-2.2c-.8.6-1.9.9-3.1.9-2.4 0-4.4-1.6-5.1-3.8H.9v2.3A9 9 0 0 0 9 18z"/><path fill="#FBBC05" d="M3.9 10.7A5.4 5.4 0 0 1 3.6 9c0-.6.1-1.2.3-1.7V5H.9a9 9 0 0 0 0 8l3-2.3z"/><path fill="#EA4335" d="M9 3.6c1.3 0 2.5.5 3.4 1.3L15 2.3A9 9 0 0 0 .9 5l3 2.3C4.6 5.2 6.6 3.6 9 3.6z"/></svg>
            {{ signUp() ? 'Sign up with Gmail' : 'Continue with Gmail' }}
          </button>
          <button type="button" class="provider microsoft" (click)="provider('microsoft')" [disabled]="busy()">
            <svg viewBox="0 0 21 21" aria-hidden="true"><rect x="1" y="1" width="9" height="9" fill="#f25022"/><rect x="11" y="1" width="9" height="9" fill="#7fba00"/><rect x="1" y="11" width="9" height="9" fill="#00a4ef"/><rect x="11" y="11" width="9" height="9" fill="#ffb900"/></svg>
            {{ signUp() ? 'Sign up with Outlook' : 'Continue with Outlook' }}
          </button>
          <p class="legal">Personal Microsoft accounts only. Work and school accounts are refused.</p>
          <p class="switch">
            {{ signUp() ? 'Already have an account?' : "Don't have an account?" }}
            <button type="button" (click)="signUp.set(!signUp())">{{ signUp() ? 'Sign in' : 'Sign up' }}</button>
          </p>
          @if (!signUp()) {
            <button type="button" class="recovery-toggle" (click)="recovery.set(!recovery())">Administrator recovery</button>
          }
          @if (!signUp() && recovery()) {
            <form (ngSubmit)="passwordLogin()">
              <label>Work email<input name="email" [(ngModel)]="email" type="email" autocomplete="username" required /></label>
              <label>Password<input name="password" [(ngModel)]="password" type="password" autocomplete="current-password" required /></label>
              <button type="submit" class="recovery-submit" [disabled]="busy()">Sign in</button>
            </form>
          }
        </div>
      </section>
    </div>
  `,
  styles: `
    .auth-page { min-height: 100vh; display: flex; background: #f4f6f8; color: #142033; }
    .brand-panel { display: none; }
    .mark { width: 56px; height: 56px; color: #1f4b99; }
    .mark svg { width: 100%; height: 100%; }
    .auth-stage { flex: 1; display: flex; align-items: center; justify-content: center; padding: 1.5rem; }
    .auth-card { width: min(420px, 100%); background: #fff; border-radius: 12px; box-shadow: 0 12px 40px rgba(20, 32, 51, 0.12); padding: 1.75rem; }
    .card-mark { display: flex; flex-direction: column; align-items: center; gap: 0.6rem; margin-bottom: 1rem; }
    .card-mark strong { font-size: 1.5rem; letter-spacing: -0.03em; }
    h2 { margin: 0.4rem 0 0.4rem; font-size: 1.35rem; }
    .subtitle, .legal { color: #526072; font-size: 0.9rem; line-height: 1.45; }
    .error { background: #fef2f2; border: 1px solid #fecaca; color: #991b1b; border-radius: 8px; padding: 0.7rem 0.9rem; }
    .provider { width: 100%; min-height: 48px; display: flex; align-items: center; justify-content: center; gap: 0.65rem; font-weight: 700; margin-top: 0.7rem; }
    .provider svg { width: 18px; height: 18px; }
    .google { background: #fff; color: #142033; border: 1px solid #c5ced8; }
    .microsoft { background: #142033; color: #fff; border-color: #142033; }
    .microsoft svg { background: #fff; border-radius: 2px; }
    .legal { text-align: center; font-size: 0.75rem; }
    .mode { display: grid; grid-template-columns: 1fr 1fr; gap: 0.25rem; padding: 0.2rem; background: #eef2f6; border-radius: 10px; }
    .mode button { background: transparent; color: #526072; border: 0; min-height: 40px; }
    .mode button.on { background: #fff; color: #1f4b99; }
    .switch { text-align: center; color: #526072; font-size: 0.85rem; }
    .switch button { width: auto; display: inline; background: transparent; color: #1f4b99; border: 0; font-weight: 700; padding: 0.2rem 0.35rem; }
    .recovery-toggle { width: auto; margin: 0.4rem auto 0; display: block; background: transparent; color: #1f4b99; border: 0; font-size: 0.8rem; }
    form { margin-top: 0.8rem; }
    label { display: block; margin: 0.55rem 0; font-size: 0.85rem; color: #526072; }
    input, .recovery-submit { width: 100%; }
    @media (min-width: 880px) {
      .brand-panel { display: flex; flex: 1; flex-direction: column; padding: 3rem; background: #142033; color: #f4f7fb; }
      .brand-panel .mark { width: 64px; height: 64px; color: #fff; }
      .brand-copy { margin-top: auto; }
      .brand-copy h1 { margin: 0; font-size: 2.25rem; letter-spacing: -0.03em; }
      .brand-copy p { max-width: 28ch; font-size: 1.125rem; color: rgba(244, 247, 251, 0.92); }
      .brand-foot { margin-top: auto; font-size: 0.75rem; color: rgba(244, 247, 251, 0.72); }
      .card-mark { display: none; }
    }
  `,
})
export class LoginComponent {
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  readonly year = new Date().getFullYear();
  readonly error = signal('');
  readonly busy = signal(false);
  readonly recovery = signal(false);
  readonly signUp = signal(false);
  email = '';
  password = '';

  async provider(kind: 'google' | 'microsoft'): Promise<void> {
    this.error.set('');
    this.busy.set(true);
    try {
      await this.session.startProvider(kind, this.signUp() ? 'signup' : 'signin');
    } catch (err) {
      this.busy.set(false);
      this.error.set(err instanceof Error ? err.message : 'Sign-in failed.');
    }
  }

  async passwordLogin(): Promise<void> {
    this.error.set('');
    this.busy.set(true);
    try {
      await this.session.loginPassword(this.email, this.password);
      await this.router.navigateByUrl('/');
    } catch (err) {
      this.busy.set(false);
      this.error.set(err instanceof Error ? err.message : 'Sign-in failed.');
    }
  }
}
