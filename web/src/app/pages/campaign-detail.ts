import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { SessionService } from '../core/session';

@Component({
  selector: 'app-campaign-detail',
  imports: [FormsModule, RouterLink],
  template: `
    <a routerLink="/campaigns">Back to campaigns</a>
    <form (ngSubmit)="save()">
      <label>Code<input [(ngModel)]="code" name="code" required /></label>
      <label>Title<input [(ngModel)]="title" name="title" required /></label>
      <label>Objective<textarea [(ngModel)]="objective" name="objective"></textarea></label>
      <label>Offer title<input [(ngModel)]="offerTitle" name="offerTitle" /></label>
      <label>Offer text<textarea [(ngModel)]="offerText" name="offerText"></textarea></label>
      <label>Start<input type="date" [(ngModel)]="startsOn" name="startsOn" required /></label>
      <label>End<input type="date" [(ngModel)]="endsOn" name="endsOn" required /></label>
      <label>Budget<input type="number" [(ngModel)]="budgetAmount" name="budgetAmount" /></label>
      <button type="submit">Save</button>
    </form>
    @if (detail()) {
      <section>
        <h2>{{ detail().title }}</h2>
        <p>Status {{ detail().status }} · Remaining {{ detail().remaining }}</p>
        <button type="button" (click)="status('ACTIVE')">Activate</button>
        <button type="button" (click)="status('PAUSED')">Pause</button>
        <button type="button" (click)="status('COMPLETED')">Complete</button>
        <h3>People</h3>
        @for (row of detail().assignments || []; track row.id) {
          <p>{{ row.userId }} · {{ row.url }}</p>
        }
      </section>
    }
    @if (error()) { <p class="error">{{ error() }}</p> }
  `,
  styles: `
    form, section { background: #fff; border: 1px solid #d7dee7; border-radius: 12px; padding: 1rem; margin-top: 1rem; }
    label { display: block; margin: 0.5rem 0; }
    input, textarea { width: 100%; }
    button { margin-right: 0.4rem; }
    .error { color: #9b2335; }
  `,
})
export class CampaignDetailComponent implements OnInit {
  private readonly session = inject(SessionService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  code = '';
  title = '';
  objective = '';
  offerTitle = '';
  offerText = '';
  startsOn = '';
  endsOn = '';
  budgetAmount = 0;
  readonly detail = signal<any>(null);
  readonly error = signal('');

  async ngOnInit(): Promise<void> {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id || id === 'new') return;
    try {
      const body = await this.session.read<any>('/api/v1/campaigns/' + id);
      this.apply(body);
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'That campaign could not be loaded.');
    }
  }

  private apply(body: any): void {
    this.detail.set(body);
    this.code = body.code;
    this.title = body.title;
    this.objective = body.objective ?? '';
    this.offerTitle = body.offerTitle ?? '';
    this.offerText = body.offerText ?? '';
    this.startsOn = body.startsOn;
    this.endsOn = body.endsOn;
    this.budgetAmount = body.budgetAmount;
  }

  async save(): Promise<void> {
    this.error.set('');
    const payload = {
      code: this.code, title: this.title, objective: this.objective, offerTitle: this.offerTitle,
      offerText: this.offerText, startsOn: this.startsOn, endsOn: this.endsOn, budgetAmount: this.budgetAmount,
      destinationType: 'FORM', ownerUserId: this.session.user()?.id,
    };
    const id = this.route.snapshot.paramMap.get('id');
    const creating = !id || id === 'new';
    try {
      const body = await this.session.read<any>(creating ? '/api/v1/campaigns' : '/api/v1/campaigns/' + id, {
        method: creating ? 'POST' : 'PATCH',
        body: JSON.stringify(payload),
      });
      await this.router.navigateByUrl('/campaigns/' + body.id);
      this.apply(body);
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Could not save.');
    }
  }

  async status(next: string): Promise<void> {
    const id = this.detail()?.id;
    try {
      this.detail.set(await this.session.read('/api/v1/campaigns/' + id + '/status', {
        method: 'POST',
        body: JSON.stringify({ status: next }),
      }));
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Status was not changed.');
    }
  }
}
