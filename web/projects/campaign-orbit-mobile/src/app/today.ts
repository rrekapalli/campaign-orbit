import { Component, inject, OnInit, signal } from '@angular/core';
import { SessionService } from '../../../../src/app/core/session';

@Component({
  selector: 'app-today',
  template: `
    <h1>Today</h1>
    @if (error()) { <p class="page-error">{{ error() }}</p> }
    @for (row of rows(); track row.id) {
      <article>
        <strong>{{ row.code }}</strong>
        <p>{{ row.title }}</p>
      </article>
    } @empty { @if (!error()) { <p>No active campaigns are assigned to you.</p> } }
  `,
  styles: `article { background: #fff; border: 1px solid #d7dee7; border-radius: 12px; padding: 0.8rem 1rem; margin-bottom: 0.6rem; }`,
})
export class TodayComponent implements OnInit {
  private readonly session = inject(SessionService);
  readonly rows = signal<Array<{ id: string; code: string; title: string }>>([]);
  readonly error = signal('');

  async ngOnInit(): Promise<void> {
    try {
      const body = await this.session.read<{ mine?: { assignments?: Array<{ id: string; code: string; title: string }> } }>('/api/v1/dashboard');
      this.rows.set(body.mine?.assignments ?? []);
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Today could not be loaded.');
    }
  }
}
