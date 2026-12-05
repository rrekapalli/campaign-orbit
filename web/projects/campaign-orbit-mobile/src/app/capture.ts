import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { SessionService } from '../../../../src/app/core/session';

@Component({
  selector: 'app-capture',
  imports: [FormsModule],
  template: `
    <h1>Lead</h1>
    @if (error()) { <p class="page-error">{{ error() }}</p> }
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
  readonly error = signal('');
  campaignId = '';
  name = '';
  phone = '';
  email = '';
  note = '';

  async ngOnInit(): Promise<void> {
    try {
      const body = await this.session.read<{ items?: Array<{ id: string; code: string }> }>('/api/v1/campaigns?status=ACTIVE&size=50');
      this.campaigns.set(body.items ?? []);
      this.campaignId = this.campaigns()[0]?.id ?? '';
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Campaigns could not be loaded.');
    }
  }

  async save(): Promise<void> {
    this.message.set('');
    try {
      await this.session.read('/api/v1/leads', {
        method: 'POST',
        body: JSON.stringify({
          campaignId: this.campaignId, name: this.name, phone: this.phone, email: this.email, note: this.note,
        }),
      });
      this.message.set('Lead saved.');
      this.name = '';
      this.phone = '';
      this.email = '';
      this.note = '';
    } catch (err) {
      this.message.set(err instanceof Error ? err.message : 'Could not save the lead.');
    }
  }
}
