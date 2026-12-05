import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { SessionService } from '../../../../src/app/core/session';

@Component({
  selector: 'app-capture',
  imports: [FormsModule],
  template: `
    <h1>Lead</h1>
    <form (ngSubmit)="save()">
      <label>Campaign
        <select [(ngModel)]="campaignId" name="campaignId" required>
          @for (row of campaigns(); track row.id) { <option [value]="row.id">{{ row.code }}</option> }
        </select>
      </label>
      <label>Name<input [(ngModel)]="name" name="name" required /></label>
      <label>Phone<input [(ngModel)]="phone" name="phone" /></label>
      <label>Email<input [(ngModel)]="email" name="email" type="email" /></label>
      <label>Note<textarea [(ngModel)]="note" name="note"></textarea></label>
      <button type="submit">Save lead</button>
    </form>
    @if (message()) { <p>{{ message() }}</p> }
  `,
  styles: `label { display: block; margin: 0.5rem 0; } input, select, textarea { width: 100%; }`,
})
export class CaptureComponent implements OnInit {
  private readonly session = inject(SessionService);
  readonly campaigns = signal<Array<{ id: string; code: string }>>([]);
  readonly message = signal('');
  campaignId = '';
  name = '';
  phone = '';
  email = '';
  note = '';

  async ngOnInit(): Promise<void> {
    const response = await this.session.api('/api/v1/campaigns?status=ACTIVE&size=50');
    const body = await response.json();
    this.campaigns.set(body.items ?? []);
    this.campaignId = this.campaigns()[0]?.id ?? '';
  }

  async save(): Promise<void> {
    const response = await this.session.api('/api/v1/leads', {
      method: 'POST',
      body: JSON.stringify({
        campaignId: this.campaignId, name: this.name, phone: this.phone, email: this.email, note: this.note,
      }),
    });
    const body = await response.json();
    this.message.set(response.ok ? 'Lead saved.' : (body.message ?? 'Could not save the lead.'));
    if (response.ok) {
      this.name = '';
      this.phone = '';
      this.email = '';
      this.note = '';
    }
  }
}
