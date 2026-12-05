import { Component, inject, OnInit, signal } from '@angular/core';
import { MtDataGridComponent, type MtColDef } from '@rrchlabs/mt-data-grid';
import { SessionService } from '../core/session';

interface LeadRow { id: string; name: string; phone: string; email: string; status: string; wonAmount: number; }

@Component({
  selector: 'app-leads',
  imports: [MtDataGridComponent],
  template: `
    @if (error()) { <p class="page-error">{{ error() }}</p> }
    <mt-data-grid [rows]="rows()" [columns]="columns" [rowId]="rowId" emptyText="No leads yet" />
  `,
  styles: `mt-data-grid { display: block; height: 70vh; background: #fff; border: 1px solid #d7dee7; border-radius: 12px; }`,
})
export class LeadsComponent implements OnInit {
  private readonly session = inject(SessionService);
  readonly rows = signal<LeadRow[]>([]);
  readonly error = signal('');
  readonly rowId = (row: LeadRow) => row.id;
  readonly columns: MtColDef<LeadRow>[] = [
    { field: 'name', header: 'Name', flex: 1 },
    { field: 'phone', header: 'Phone', width: 140 },
    { field: 'email', header: 'Email', flex: 1 },
    { field: 'status', header: 'Status', width: 120 },
    { field: 'wonAmount', header: 'Won', width: 120, align: 'right' },
  ];

  async ngOnInit(): Promise<void> {
    try {
      const body = await this.session.read<{ items?: LeadRow[] }>('/api/v1/leads?size=100');
      this.rows.set(body.items ?? []);
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Leads could not be loaded.');
    }
  }
}
