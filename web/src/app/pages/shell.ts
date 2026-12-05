import { Component, HostListener, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MtIconComponent } from '@rrchlabs/mt-data-grid/icons';
import { personaName } from '../core/personas';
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
      <div class="workspace">
        <nav class="rail" [class.open]="railOpen()" aria-label="Primary">
          <ul class="nav-menu">
            <li>
              <button type="button" class="nav-icon-btn" (click)="toggleRail()" [attr.aria-expanded]="railOpen()" [attr.aria-label]="railOpen() ? 'Collapse navigation' : 'Expand navigation'">
                <mt-icon [name]="railOpen() ? 'chevron_left' : 'chevron_right'" [size]="14" />
                <span class="btn-label">{{ railOpen() ? 'Collapse' : 'Expand' }}</span>
              </button>
            </li>
            @for (link of links; track link.path) {
              <li>
                <a class="nav-icon-btn" [routerLink]="link.path" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: link.exact }" [attr.title]="link.label">
                  <mt-icon [name]="link.icon" [size]="14" />
                  <span class="btn-label">{{ link.label }}</span>
                </a>
              </li>
            }
          </ul>
          <ul class="nav-menu nav-menu--end">
            <li>
              <a class="nav-icon-btn" routerLink="/settings" routerLinkActive="on" title="Settings">
                <mt-icon name="settings" [size]="14" />
                <span class="btn-label">Settings</span>
              </a>
            </li>
          </ul>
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
    .app { height: 100vh; display: flex; flex-direction: column; background: #f4f6f8; color: #142033; overflow: hidden; }
    header { flex: none; display: flex; align-items: center; justify-content: space-between; gap: 1rem; padding: 0.65rem 1.1rem; background: #fff; border-bottom: 1px solid #d7dee7; }
    .brand { display: flex; align-items: center; gap: 0.7rem; min-width: 0; }
    .mark { width: 32px; height: 32px; color: #1f4b99; flex: none; }
    .mark svg { width: 100%; height: 100%; display: block; }
    .brand strong { font-size: 1.05rem; letter-spacing: -0.03em; }
    .profile { position: relative; }
    .avatar { width: 36px; height: 36px; border-radius: 50%; padding: 0; display: grid; place-items: center; background: #142033; border: 0; color: #fff; font-weight: 700; font-size: 0.75rem; }
    .menu { position: absolute; right: 0; top: calc(100% + 0.45rem); z-index: 5; min-width: 220px; background: #fff; border: 1px solid #d7dee7; border-radius: 12px; box-shadow: 0 12px 32px rgba(20, 32, 51, 0.12); padding: 0.85rem; }
    .who { margin: 0; font-weight: 700; }
    .meta { margin: 0.15rem 0 0; color: #526072; font-size: 0.85rem; }
    .sign-out { width: 100%; margin-top: 0.75rem; background: transparent; color: #1f4b99; border-color: #c5ced8; }
    .workspace { flex: 1; display: flex; min-height: 0; }
    .rail {
      width: 52px; flex: none; align-self: stretch;
      background: #fff; color: #5c6570;
      border-right: 1px solid #d7dee7;
      box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
      display: flex; flex-direction: column; overflow: hidden;
      transition: width 0.18s ease;
    }
    .rail.open { width: 196px; }
    .nav-menu { list-style: none; margin: 0; padding: 0.25rem 0; display: flex; flex-direction: column; gap: 2px; min-height: 0; }
    .nav-menu--end { margin-top: auto; flex: none; border-top: 1px solid #d7dee7; padding-top: 0.25rem; }
    .nav-menu li { display: flex; justify-content: center; }
    .nav-icon-btn {
      background: transparent; border: 0; box-shadow: none; cursor: pointer;
      color: #5c6570; text-decoration: none;
      display: flex; flex-direction: column; align-items: center; justify-content: center;
      width: 100%; min-height: 40px; gap: 2px; padding: 0.35rem 0.15rem;
      border-radius: 2px; position: relative;
    }
    .btn-label {
      display: block; width: 100%; box-sizing: border-box; padding: 0 1px;
      font-size: 8px; font-weight: 600; line-height: 1.1; letter-spacing: 0;
      text-transform: uppercase; text-align: center; white-space: nowrap;
    }
    .rail.open .nav-icon-btn { flex-direction: row; justify-content: flex-start; gap: 0.55rem; padding: 0.45rem 0.7rem; min-height: 36px; }
    .rail.open .btn-label { width: auto; font-size: 13px; font-weight: 600; text-transform: none; text-align: left; letter-spacing: -0.01em; }
    .nav-icon-btn:hover { background: #eef2f7; color: #1f4b99; }
    .nav-icon-btn.on { background: #1f4b99; color: #fff; }
    .nav-icon-btn.on:hover { opacity: 0.92; }
    main { flex: 1; min-width: 0; min-height: 0; overflow: auto; padding: 1.2rem 1.5rem 1.5rem; }
    footer { flex: none; display: flex; justify-content: flex-end; padding: 0.55rem 1.1rem; background: #fff; border-top: 1px solid #d7dee7; color: #526072; font-size: 0.75rem; }
  `,
})
export class ShellComponent {
  readonly session = inject(SessionService);
  private readonly router = inject(Router);
  readonly year = new Date().getFullYear();
  readonly menuOpen = signal(false);
  readonly railOpen = signal(initialRail());
  readonly personaName = personaName;
  readonly links: NavLink[] = [
    { path: '/', label: 'Home', icon: 'home', exact: true },
    { path: '/campaigns', label: 'Campaigns', icon: 'briefcase', exact: false },
    { path: '/leads', label: 'Leads', icon: 'list', exact: false },
    { path: '/notifications', label: 'Alerts', icon: 'inbox', exact: false },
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
  return false;
}
