import { Component, inject, OnInit, signal } from '@angular/core';
import { SessionService } from '../../../../src/app/core/session';

@Component({
  selector: 'app-results',
  template: `
    <h1>Results</h1>
    @if (error()) { <p class="page-error">{{ error() }}</p> }
    <p>Source is the link captured on the lead.</p>
    <article><span>Visits</span><strong>{{ visits() }}</strong></article>
    <article><span>Leads</span><strong>{{ leads() }}</strong></article>
    <article><span>Won amount</span><strong>{{ won() }}</strong></article>
  `,
  styles: `article { background: #fff; border: 1px solid #d7dee7; border-radius: 12px; padding: 0.9rem 1rem; margin-bottom: 0.6rem; display: flex; justify-content: space-between; }`,
})
export class ResultsComponent implements OnInit {
  private readonly session = inject(SessionService);
  readonly visits = signal(0);
  readonly leads = signal(0);
  readonly won = signal('0');
  readonly error = signal('');

  async ngOnInit(): Promise<void> {
    try {
      const body = await this.session.read<{ mine?: { visits?: number; leads?: number; wonAmount?: number } }>('/api/v1/dashboard');
      this.visits.set(body.mine?.visits ?? 0);
      this.leads.set(body.mine?.leads ?? 0);
      this.won.set(String(body.mine?.wonAmount ?? 0));
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Results could not be loaded.');
    }
  }
}
