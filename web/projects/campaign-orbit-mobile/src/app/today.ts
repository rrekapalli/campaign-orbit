import { Component, inject, OnInit, signal } from '@angular/core';
import { SessionService } from '../../../../src/app/core/session';

@Component({
  selector: 'app-today',
  template: `
    <h1>Today</h1>
    @for (row of rows(); track row.id) {
      <article>
        <strong>{{ row.code }}</strong>
        <p>{{ row.title }}</p>
      </article>
    } @empty { <p>No active campaigns are assigned to you.</p> }
  `,
  styles: `article { background: #fff; border: 1px solid #d7dee7; border-radius: 12px; padding: 0.8rem 1rem; margin-bottom: 0.6rem; }`,
})
export class TodayComponent implements OnInit {
  private readonly session = inject(SessionService);
  readonly rows = signal<Array<{ id: string; code: string; title: string }>>([]);
  async ngOnInit(): Promise<void> {
    const response = await this.session.api('/api/v1/dashboard');
    const body = await response.json();
    this.rows.set(body.mine?.assignments ?? []);
  }
}
