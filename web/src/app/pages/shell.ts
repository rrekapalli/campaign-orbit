import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MtIconComponent } from '@rrchlabs/mt-data-grid/icons';
import { SessionService } from '../core/session';

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MtIconComponent],
  template: `
    <div class="shell">
      <aside>
        <strong>Campaign Orbit</strong>
        <a routerLink="/" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }"><mt-icon name="home" /> Home</a>
        <a routerLink="/campaigns" routerLinkActive="on"><mt-icon name="briefcase" /> Campaigns</a>
        <a routerLink="/leads" routerLinkActive="on"><mt-icon name="list" /> Leads</a>
        <a routerLink="/notifications" routerLinkActive="on"><mt-icon name="inbox" /> Alerts</a>
        <a routerLink="/settings" routerLinkActive="on"><mt-icon name="settings" /> Settings</a>
        <button type="button" (click)="logout()">Sign out</button>
      </aside>
      <section>
        <header>
          <div>
            <p>{{ session.user()?.companyName || 'Campaign Orbit' }}</p>
            <h1>Sales and marketing desk</h1>
          </div>
          <span>{{ session.user()?.name }} · {{ session.user()?.role }}</span>
        </header>
        <router-outlet />
      </section>
    </div>
  `,
  styles: `
    .shell { display: grid; grid-template-columns: 220px 1fr; min-height: 100vh; }
    aside { background: #142033; color: #fff; padding: 1.2rem; display: flex; flex-direction: column; gap: 0.4rem; }
    aside a, aside button { color: #d7e2f2; text-decoration: none; background: transparent; border: 0; text-align: left; padding: 0.55rem 0.4rem; border-radius: 8px; }
    aside a.on, aside a:hover { background: #1f4b99; color: #fff; }
    aside button { margin-top: auto; }
    section { padding: 1.2rem 1.5rem 2rem; }
    header { display: flex; justify-content: space-between; align-items: end; margin-bottom: 1rem; }
    header p { margin: 0; color: #1f4b99; font-weight: 700; letter-spacing: 0.04em; text-transform: uppercase; font-size: 0.75rem; }
    header h1 { margin: 0.15rem 0 0; font-size: 1.4rem; }
    @media (max-width: 800px) {
      .shell { grid-template-columns: 1fr; }
      aside { flex-direction: row; flex-wrap: wrap; }
    }
  `,
})
export class ShellComponent {
  readonly session = inject(SessionService);
  private readonly router = inject(Router);

  async logout(): Promise<void> {
    await this.session.logout();
    await this.router.navigateByUrl('/login');
  }
}
