import { Component, HostListener, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MtIconComponent } from '@rrchlabs/mt-data-grid/icons';
import { personaName } from '../../../../src/app/core/personas';
import { SessionService } from '../../../../src/app/core/session';
import { CaptureComponent } from './capture';
import { ShareComponent } from './share';
import { TodayComponent } from './today';

@Component({
  selector: 'app-mobile-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MtIconComponent, ShareComponent, CaptureComponent, TodayComponent],
  template: `
    <div class="phone">
      <header>
        <strong>Campaign Orbit</strong>
        <div class="profile" (click)="$event.stopPropagation()">
          <button type="button" class="avatar" (click)="menuOpen.set(!menuOpen())" [attr.aria-expanded]="menuOpen()" aria-haspopup="menu" [attr.aria-label]="'Account for ' + (session.user()?.name || 'signed in user')">
            @if (initials()) {
              <span>{{ initials() }}</span>
            } @else {
              <mt-icon name="person" [size]="18" />
            }
          </button>
          @if (menuOpen()) {
            <div class="menu" role="menu">
              <p class="who">{{ session.user()?.name }}</p>
              <p class="meta">{{ session.user()?.email }}</p>
              <p class="meta">{{ personaName(session.user()?.role) }}</p>
              <button type="button" class="sign-out" (click)="logout()">Sign out</button>
            </div>
          }
        </div>
      </header>
      <main>
        @if (wide() && !onResults()) {
          <app-today />
          <div class="split">
            <app-share />
            <app-capture />
          </div>
        } @else {
          <router-outlet />
        }
      </main>
      <nav [class.rail]="wide()">
        <a routerLink="/" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }"><mt-icon name="home" /><span>Today</span></a>
        @if (!wide()) {
          <a routerLink="/share" routerLinkActive="on"><mt-icon name="share" /><span>Share</span></a>
          <a routerLink="/lead" routerLinkActive="on"><mt-icon name="add" /><span>Lead</span></a>
        }
        <a routerLink="/results" routerLinkActive="on"><mt-icon name="chart" /><span>Results</span></a>
      </nav>
    </div>
  `,
  styles: `
    .phone { min-height: 100vh; display: flex; flex-direction: column; }
    header, nav { display: flex; align-items: center; justify-content: space-between; padding: 0.8rem 1rem; background: #142033; color: #fff; }
    header { position: relative; z-index: 4; }
    .profile { position: relative; }
    .avatar { width: 36px; height: 36px; border-radius: 50%; padding: 0; display: grid; place-items: center; background: #fff; border: 0; color: #142033; font-weight: 700; font-size: 0.75rem; }
    .menu { position: absolute; right: 0; top: calc(100% + 0.45rem); z-index: 6; min-width: 220px; background: #fff; border: 1px solid #d7dee7; border-radius: 12px; box-shadow: 0 12px 32px rgba(20, 32, 51, 0.16); padding: 0.85rem; color: #142033; text-align: left; }
    .who { margin: 0; font-weight: 700; }
    .meta { margin: 0.15rem 0 0; color: #526072; font-size: 0.85rem; }
    .sign-out { width: 100%; margin-top: 0.75rem; background: transparent; color: #1f4b99; border-color: #c5ced8; }
    main { flex: 1; padding: 1rem; }
    nav { justify-content: space-around; }
    nav a { color: #d7e2f2; text-decoration: none; display: flex; flex-direction: column; align-items: center; gap: 0.15rem; font-size: 0.75rem; }
    nav a.on { color: #fff; }
    .split { display: grid; grid-template-columns: 1fr 1fr; gap: 1rem; align-items: start; }
    @media (min-width: 800px) {
      .phone { display: grid; grid-template-columns: 88px 1fr; grid-template-rows: auto 1fr; }
      header { grid-column: 2; }
      nav { grid-row: 1 / span 2; flex-direction: column; justify-content: flex-start; gap: 1rem; }
      main { grid-column: 2; }
    }
  `,
})
export class MobileShellComponent {
  readonly session = inject(SessionService);
  private readonly router = inject(Router);
  readonly menuOpen = signal(false);
  readonly personaName = personaName;
  readonly wide = signal(globalThis.matchMedia?.('(min-width: 800px)').matches ?? false);

  @HostListener('window:resize')
  onResize(): void {
    this.wide.set(globalThis.matchMedia?.('(min-width: 800px)').matches ?? false);
  }

  @HostListener('document:click')
  closeMenu(): void {
    this.menuOpen.set(false);
  }

  initials(): string {
    const parts = (this.session.user()?.name ?? '').trim().split(/\s+/).filter(Boolean);
    if (!parts.length) return '';
    const last = parts.length > 1 ? parts[parts.length - 1][0] : '';
    return (parts[0][0] + last).toUpperCase();
  }

  onResults(): boolean {
    return this.router.url.includes('results');
  }

  async logout(): Promise<void> {
    this.menuOpen.set(false);
    await this.session.logout();
    await this.router.navigateByUrl('/login');
  }
}
