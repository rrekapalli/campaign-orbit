import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MtIconComponent } from '@rrchlabs/mt-data-grid/icons';
import { SessionService } from '../../../../src/app/core/session';

@Component({
  selector: 'app-mobile-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MtIconComponent],
  template: `
    <div class="phone">
      <header>
        <strong>Campaign Orbit</strong>
        <button type="button" (click)="logout()">Sign out</button>
      </header>
      <main><router-outlet /></main>
      <nav>
        <a routerLink="/" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }"><mt-icon name="home" /><span>Today</span></a>
        <a routerLink="/share" routerLinkActive="on"><mt-icon name="share" /><span>Share</span></a>
        <a routerLink="/lead" routerLinkActive="on"><mt-icon name="add" /><span>Lead</span></a>
        <a routerLink="/results" routerLinkActive="on"><mt-icon name="chart" /><span>Results</span></a>
      </nav>
    </div>
  `,
  styles: `
    .phone { min-height: 100vh; display: flex; flex-direction: column; }
    header, nav { display: flex; align-items: center; justify-content: space-between; padding: 0.8rem 1rem; background: #142033; color: #fff; }
    header button { width: auto; }
    main { flex: 1; padding: 1rem; }
    nav { justify-content: space-around; }
    nav a { color: #d7e2f2; text-decoration: none; display: flex; flex-direction: column; align-items: center; gap: 0.15rem; font-size: 0.75rem; }
    nav a.on { color: #fff; }
    @media (min-width: 800px) {
      .phone { display: grid; grid-template-columns: 88px 1fr; grid-template-rows: auto 1fr; }
      header { grid-column: 2; }
      nav { grid-row: 1 / span 2; flex-direction: column; justify-content: flex-start; gap: 1rem; }
      main { grid-column: 2; }
    }
  `,
})
export class MobileShellComponent {
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  async logout(): Promise<void> {
    await this.session.logout();
    await this.router.navigateByUrl('/login');
  }
}
