import { Component, inject, OnInit, signal } from '@angular/core';
import { D3ChartComponent } from '@rrchlabs/d3-chart';
import { TileComponent } from '@rrchlabs/d3-tile';
import { SessionService } from '../core/session';

@Component({
  selector: 'app-home',
  imports: [TileComponent, D3ChartComponent],
  template: `
    <p class="note">Source is the link captured on the lead.</p>
    @if (error()) { <p class="page-error">{{ error() }}</p> }
    <div class="tiles">
      @for (tile of tiles(); track tile['description']) {
        <vis-tile [widget]="asWidget(tile)" />
      }
    </div>
    <div class="chart">
      <vis-d3-chart [widget]="chart" />
    </div>
  `,
  styles: `
    .note { color: #526072; }
    .tiles { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 0.8rem; }
    .chart { height: 320px; margin-top: 1rem; background: #fff; border: 1px solid #d7dee7; border-radius: 12px; padding: 0.5rem; }
  `,
})
export class HomeComponent implements OnInit {
  private readonly session = inject(SessionService);
  readonly tiles = signal<Array<Record<string, string>>>([]);
  readonly error = signal('');
  readonly tileWidget = { id: 'tile', x: 0, y: 0, cols: 2, rows: 2, position: { x: 0, y: 0, cols: 2, rows: 2 }, config: { options: {} } };
  asWidget(options: Record<string, string>) {
    return { ...this.tileWidget, config: { options } };
  }
  chart = {
    id: 'campaigns',
    x: 0,
    y: 0,
    cols: 8,
    rows: 4,
    position: { x: 0, y: 0, cols: 8, rows: 4 },
    config: { options: { chartType: 'bar', categories: [] as string[], series: [{ name: 'Won amount', data: [] as number[] }] } },
  };

  async ngOnInit(): Promise<void> {
    try {
      await this.load();
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'The dashboard could not be loaded.');
    }
  }

  private async load(): Promise<void> {
    const body = await this.session.read<Record<string, unknown>>('/api/v1/dashboard');
    if (body['scope'] === 'mine') {
      const mine = (body['mine'] ?? {}) as Record<string, unknown>;
      this.tiles.set([
        tile(String(mine['leads'] ?? 0), 'My leads', '#1f4b99'),
        tile(String(mine['wonAmount'] ?? 0), 'My won amount', '#0f7b4c'),
        tile(String(mine['visits'] ?? 0), 'My visits', '#8a5a00'),
      ]);
      return;
    }
    this.tiles.set([
      tile(String(body['leads'] ?? 0), 'Leads', '#1f4b99'),
      tile(String(body['wonAmount'] ?? 0), 'Won amount', '#0f7b4c'),
      tile(String(body['spend'] ?? 0), 'Spend', '#8a5a00'),
      tile(String(body['won'] ?? 0), 'Won leads', '#243044'),
    ]);
    const rows = (body['byCampaign'] ?? []) as Array<{ title: string; won_amount: number }>;
    this.chart = {
      ...this.chart,
      config: {
        options: {
          chartType: 'bar',
          categories: rows.map((row) => row.title),
          series: [{ name: 'Won amount', data: rows.map((row) => Number(row.won_amount)) }],
        },
      },
    };
  }
}

function tile(value: string, description: string, color: string) {
  return { value, change: '', changeType: 'neutral', icon: '', color: '#fff', backgroundColor: color, description };
}
