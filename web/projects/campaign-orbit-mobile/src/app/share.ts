import { Component, inject, OnInit, signal } from '@angular/core';
import { SessionService } from '../../../../src/app/core/session';

@Component({
  selector: 'app-share',
  template: `
    <h1>Share</h1>
    @for (row of rows(); track row.id) {
      <article>
        <strong>{{ row.code }}</strong>
        <p>{{ row.url }}</p>
        @if (row.url) { <button type="button" (click)="share(row.url)">Share link</button> }
      </article>
    } @empty { <p>Activate a campaign you are assigned to, then your link appears here.</p> }
  `,
  styles: `article { background: #fff; border: 1px solid #d7dee7; border-radius: 12px; padding: 0.8rem 1rem; margin-bottom: 0.6rem; } button { width: auto; }`,
})
export class ShareComponent implements OnInit {
  private readonly session = inject(SessionService);
  readonly rows = signal<Array<{ id: string; code: string; url: string }>>([]);

  async ngOnInit(): Promise<void> {
    const list = await this.session.api('/api/v1/campaigns?status=ACTIVE&size=50');
    const body = await list.json();
    const rows = [];
    for (const campaign of body.items ?? []) {
      const links = await this.session.api('/api/v1/campaigns/' + campaign.id + '/links');
      const assigned = await links.json();
      const mine = (assigned as Array<{ url: string }>)[0];
      rows.push({ id: campaign.id, code: campaign.code, url: mine?.url ?? '' });
    }
    this.rows.set(rows);
  }

  async share(url: string): Promise<void> {
    if (navigator.share) {
      await navigator.share({ url, title: 'Campaign Orbit' });
    } else {
      await navigator.clipboard.writeText(url);
    }
  }
}
