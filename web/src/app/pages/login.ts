import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { SessionService } from '../core/session';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  template: `
    <main class="login">
      <section>
        <p class="eyebrow">Campaign Orbit</p>
        <h1>Plan. Assign. Share. Measure.</h1>
        <p class="lede">The working view of every campaign, the people running it, and the revenue they brought in.</p>
        <button type="button" (click)="provider('google')">Continue with Gmail</button>
        <button type="button" (click)="provider('microsoft')">Continue with Outlook</button>
        <form (ngSubmit)="passwordLogin()">
          <label>Work email<input name="email" [(ngModel)]="email" type="email" required /></label>
          <label>Password<input name="password" [(ngModel)]="password" type="password" required /></label>
          <button type="submit">Sign in</button>
        </form>
        @if (error()) { <p class="error">{{ error() }}</p> }
      </section>
    </main>
  `,
  styles: `
    .login { min-height: 100vh; display: grid; place-items: center; padding: 2rem; }
    section { width: min(28rem, 100%); background: #fff; border: 1px solid #d7dee7; border-radius: 12px; padding: 2rem; }
    .eyebrow { letter-spacing: 0.08em; text-transform: uppercase; color: #1f4b99; font-size: 0.75rem; font-weight: 700; }
    h1 { margin: 0.4rem 0; font-size: 1.8rem; }
    .lede { color: #526072; }
    button, input { width: 100%; }
    button { margin-top: 0.6rem; }
    form { margin-top: 1.2rem; border-top: 1px solid #e6ebf1; padding-top: 1rem; }
    label { display: block; margin: 0.6rem 0; font-size: 0.85rem; color: #526072; }
    .error { color: #9b2335; }
  `,
})
export class LoginComponent {
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  email = '';
  password = '';
  readonly error = signal('');

  async provider(kind: 'google' | 'microsoft'): Promise<void> {
    this.error.set('');
    try {
      await this.session.startProvider(kind);
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Sign-in failed.');
    }
  }

  async passwordLogin(): Promise<void> {
    this.error.set('');
    try {
      await this.session.loginPassword(this.email, this.password);
      await this.router.navigateByUrl('/');
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Sign-in failed.');
    }
  }
}
