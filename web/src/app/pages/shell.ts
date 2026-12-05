import { Component, HostListener, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MtIconComponent } from '@rrchlabs/mt-data-grid/icons';
import { SessionService } from '../core/session';

interface NavLink {
  path: string;
  label: string;
  icon: string;
  exact: boolean;
}

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MtIconComponent],
  template: `
    <div class="app">
      <header>
        <div class="brand">
          <span class="mark" aria-hidden="true">
            <svg viewBox="0 0 48 48"><circle cx="24" cy="24" r="16" fill="none" stroke="currentColor" stroke-width="2.4"/><path d="M24 8v32M10 24h28M14 14c6 4 14 4 20 0M14 34c6-4 14-4 20 0" fill="none" stroke="currentColor" stroke-width="2.2"/></svg>
          </span>
          <strong>Campaign Orbit</strong>
        </div>
        <div class="profile" (click)="$event.stopPropagation()">
          <button type="button" class="avatar" (click)="menuOpen.set(!menuOpen())" [attr.aria-expanded]="menuOpen()" aria-haspopup="menu" [attr.aria-label]="'Account for ' + (session.user()?.name || 'signed in user')">
            @if (initials()) {
              <span>{{ initials() }}</span>
            } @else {
              <mt-icon name="person" [size]="20" />
            }
          </button>
          @if (menuOpen()) {
            <div class="menu" role="menu">
              <p class="who">{{ session.user()?.name }}</p>
              <p class="meta">{{ session.user()?.email }}</p>
              <p class="meta">{{ session.user()?.role }}</p>
              <button type="button" class="sign-out" (click)="logout()">Sign out</button>
            </div>
          }
        </div>
      </header>
      <div class="workspace">
        <nav class="rail" [class.open]="railOpen()" aria-label="Primary">
          <button type="button" class="toggle" (click)="toggleRail()" [attr.aria-expanded]="railOpen()" [attr.aria-label]="railOpen() ? 'Collapse navigation' : 'Expand navigation'">
            <mt-icon [name]="railOpen() ? 'chevron_left' : 'chevron_right'" [size]="20" />
            <span>Menu</span>
          </button>
          @for (link of links; track link.path) {
            <a [routerLink]="link.path" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: link.exact }" [attr.title]="railOpen() ? null : link.label" [attr.aria-label]="link.label">
              <mt-icon [name]="link.icon" [size]="20" />
              <span>{{ link.label }}</span>
            </a>
          }
        </nav>
        <main>
          <router-outlet />
        </main>
      </div>
      <footer>
        <span>© {{ year }} Campaign Orbit</span>
      </footer>
    </div>
  `,
  styles: `
    .app { min-height: 100vh; display: flex; flex-direction: column; background: #f4f6f8; color: #142033; }
    header { display: flex; align-items: center; justify-content: space-between; gap: 1rem; padding: 0.75rem 1.25rem; background: #fff; border-bottom: 1px solid #d7dee7; }
    .brand { display: flex; align-items: center; gap: 0.7rem; min-width: 0; }
    .mark { width: 36px; height: 36px; color: #1f4b99; flex: none; }
    .mark svg { width: 100%; height: 100%; display: block; }
    .brand strong { font-size: 1.15rem; letter-spacing: -0.03em; }
    .profile { position: relative; }
    .avatar { width: 40px; height: 40px; border-radius: 50%; padding: 0; display: grid; place-items: center; background: #142033; border-color: #142033; font-weight: 700; }
    .menu { position: absolute; right: 0; top: calc(100% + 0.45rem); z-index: 2; min-width: 220px; background: #fff; border: 1px solid #d7dee7; border-radius: 12px; box-shadow: 0 12px 32px rgba(20, 32, 51, 0.12); padding: 0.85rem; }
    .who { margin: 0; font-weight: 700; }
    .meta { margin: 0.15rem 0 0; color: #526072; font-size: 0.85rem; }
    .sign-out { width: 100%; margin-top: 0.75rem; background: transparent; color: #1f4b99; border-color: #c5ced8; }
    .workspace { flex: 1; display: flex; align-items: stretch; min-height: 0; }
    .rail { width: 72px; background: #142033; color: #fff; display: flex; flex-direction: column; gap: 0.25rem; padding: 0.65rem; transition: width 0.18s ease; }
    .rail.open { width: 220px; }
    .rail a, .toggle { display: flex; align-items: center; gap: 0.75rem; color: #d7e2f2; text-decoration: none; background: transparent; border: 0; text-align: left; padding: 0.65rem; border-radius: 8px; white-space: nowrap; overflow: hidden; }
    .rail a.on, .rail a:hover, .toggle:hover { background: #1f4b99; color: #fff; }
    .rail:not(.open) a span, .rail:not(.open) .toggle span { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip: rect(0, 0, 0, 0); border: 0; }
    main { flex: 1; min-width: 0; padding: 1.2rem 1.5rem 1.5rem; }
    footer { display: flex; justify-content: flex-end; padding: 0.75rem 1.25rem 1rem; color: #526072; font-size: 0.75rem; }
  `,
})
export class ShellComponent {
  readonly session = inject(SessionService);
  private readonly router = inject(Router);
  readonly year = new Date().getFullYear();
  readonly menuOpen = signal(false);
  readonly railOpen = signal(initialRail());
  readonly links: NavLink[] = [
    { path: '/', label: 'Home', icon: 'home', exact: true },
    { path: '/campaigns', label: 'Campaigns', icon: 'briefcase', exact: false },
    { path: '/leads', label: 'Leads', icon: 'list', exact: false },
    { path: '/notifications', label: 'Alerts', icon: 'inbox', exact: false },
    { path: '/settings', label: 'Settings', icon: 'settings', exact: false },
  ];

  @HostListener('document:click')
  closeMenu(): void {
    this.menuOpen.set(false);
  }

  toggleRail(): void {
    this.railOpen.update((open) => !open);
    localStorage.setItem('co_rail', this.railOpen() ? 'open' : 'closed');
  }

  initials(): string {
    const parts = (this.session.user()?.name ?? '').trim().split(/\s+/).filter(Boolean);
    if (!parts.length) return '';
    const last = parts.length > 1 ? parts[parts.length - 1][0] : '';
    return (parts[0][0] + last).toUpperCase();
  }

  async logout(): Promise<void> {
    this.menuOpen.set(false);
    await this.session.logout();
    await this.router.navigateByUrl('/login');
  }
}

function initialRail(): boolean {
  const saved = localStorage.getItem('co_rail');
  if (saved === 'open' || saved === 'closed') return saved === 'open';
  return globalThis.matchMedia?.('(min-width: 800px)').matches ?? true;
}
