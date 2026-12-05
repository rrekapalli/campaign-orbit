import { Component, inject, OnInit, signal } from '@angular/core';
import { SessionService } from '../../../../src/app/core/session';

@Component({
  selector: 'app-share',
  template: `
    <h1>Share</h1>
    @if (error()) { <p class="page-error">{{ error() }}</p> }
    @for (row of rows(); track row.id) {
      <article>
        <strong>{{ row.code }}</strong>
        <p>{{ row.url }}</p>
        @if (row.url) { <button type="button" (click)="share(row.url)">Share link</button> }
      </article>
    } @empty { @if (!error()) { <p>Activate a campaign you are assigned to, then your link appears here.</p> } }
  `,
  styles: `article { background: #fff; border: 1px solid #d7dee7; border-radius: 12px; padding: 0.8rem 1rem; margin-bottom: 0.6rem; } button { width: auto; }`,
})
export class ShareComponent implements OnInit {
  private readonly session = inject(SessionService);
  readonly rows = signal<Array<{ id: string; code: string; url: string }>>([]);
  readonly error = signal('');

  async ngOnInit(): Promise<void> {
    try {
      const body = await this.session.read<{ items?: Array<{ id: string; code: string }> }>('/api/v1/campaigns?status=ACTIVE&size=50');
      const rows = [];
      for (const campaign of body.items ?? []) {
        const assigned = await this.session.read<Array<{ url: string }>>('/api/v1/campaigns/' + campaign.id + '/links');
        rows.push({ id: campaign.id, code: campaign.code, url: assigned[0]?.url ?? '' });
      }
      this.rows.set(rows);
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Links could not be loaded.');
    }
  }

  async share(url: string): Promise<void> {
    try {
      if (navigator.share) {
        await navigator.share({ url, title: 'Campaign Orbit' });
      } else {
        await navigator.clipboard.writeText(url);
      }
    } catch (err) {
      if (err instanceof DOMException && err.name === 'AbortError') return;
      this.error.set('The link could not be shared.');
    }
  }
}
