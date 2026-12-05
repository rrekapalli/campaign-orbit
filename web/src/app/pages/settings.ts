import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { SessionService } from '../core/session';

@Component({
  selector: 'app-settings',
  imports: [FormsModule],
  template: `
    <h2>Company</h2>
    @if (error()) { <p class="page-error">{{ error() }}</p> }
    @if (company()) {
      <p>{{ company().name }} · {{ company().currencyCode }} · {{ company().timeZone }}</p>
    }
    @if (session.user()?.role === 'ADMIN') {
      <h2>Invite a user</h2>
      <form (ngSubmit)="invite()">
        <input [(ngModel)]="name" name="name" placeholder="Name" required />
        <input [(ngModel)]="email" name="email" placeholder="Email" type="email" required />
        <select [(ngModel)]="role" name="role">
          <option>CONTRIBUTOR</option>
          <option>MANAGER</option>
          <option>VIEWER</option>
          <option>ADMIN</option>
        </select>
        <button type="submit">Invite</button>
      </form>
      @if (message()) { <p>{{ message() }}</p> }
    }
  `,
  styles: `input, select, button { margin-right: 0.4rem; }`,
})
export class SettingsComponent implements OnInit {
  readonly session = inject(SessionService);
  readonly company = signal<any>(null);
  readonly message = signal('');
  readonly error = signal('');
  name = '';
  email = '';
  role = 'CONTRIBUTOR';

  async ngOnInit(): Promise<void> {
    try {
      this.company.set(await this.session.read('/api/v1/company'));
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Company settings could not be loaded.');
    }
  }

  async invite(): Promise<void> {
    this.message.set('');
    try {
      await this.session.read('/api/v1/users', {
        method: 'POST',
        body: JSON.stringify({ name: this.name, email: this.email, role: this.role }),
      });
      this.message.set('Invited ' + this.email);
    } catch (err) {
      this.message.set(err instanceof Error ? err.message : 'Could not invite that person.');
    }
  }
}
