import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { SessionService } from '../core/session';

@Component({
  selector: 'app-settings',
  imports: [FormsModule],
  template: `
    <h2>Company</h2>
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
  name = '';
  email = '';
  role = 'CONTRIBUTOR';

  async ngOnInit(): Promise<void> {
    const response = await this.session.api('/api/v1/company');
    this.company.set(await response.json());
  }

  async invite(): Promise<void> {
    const response = await this.session.api('/api/v1/users', {
      method: 'POST',
      body: JSON.stringify({ name: this.name, email: this.email, role: this.role }),
    });
    this.message.set(response.ok ? 'Invited ' + this.email : 'Could not invite that person.');
  }
}
