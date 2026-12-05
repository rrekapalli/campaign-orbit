import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MtDataGridComponent, type MtColDef } from '@rrchlabs/mt-data-grid';
import { SessionService } from '../core/session';

interface CampaignRow { id: string; code: string; title: string; status: string; budgetAmount: number; startsOn: string; endsOn: string; }

@Component({
  selector: 'app-campaigns',
  imports: [MtDataGridComponent, RouterLink, FormsModule],
  template: `
    <div class="bar">
      <a routerLink="/campaigns/new">New campaign</a>
    </div>
    @if (error()) { <p class="page-error">{{ error() }}</p> }
    <mt-data-grid [rows]="rows()" [columns]="columns" [rowId]="rowId" emptyText="No campaigns yet" />
  `,
  styles: `
    .bar { display: flex; justify-content: flex-end; margin-bottom: 0.6rem; }
    a { background: #1f4b99; color: #fff; text-decoration: none; padding: 0.45rem 0.8rem; border-radius: 8px; }
    mt-data-grid { display: block; height: 70vh; background: #fff; border: 1px solid #d7dee7; border-radius: 12px; }
  `,
})
export class CampaignsComponent implements OnInit {
  private readonly session = inject(SessionService);
  readonly rows = signal<CampaignRow[]>([]);
  readonly error = signal('');
  readonly rowId = (row: CampaignRow) => row.id;
  readonly columns: MtColDef<CampaignRow>[] = [
    { field: 'code', header: 'Code', width: 120 },
    { field: 'title', header: 'Campaign', flex: 1 },
    { field: 'status', header: 'Status', width: 120 },
    { field: 'budgetAmount', header: 'Budget', width: 120, align: 'right' },
    { field: 'startsOn', header: 'Start', width: 120 },
    { field: 'endsOn', header: 'End', width: 120 },
  ];

  async ngOnInit(): Promise<void> {
    try {
      const body = await this.session.read<{ items?: CampaignRow[] }>('/api/v1/campaigns?size=100');
      this.rows.set(body.items ?? []);
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Campaigns could not be loaded.');
    }
  }
}
