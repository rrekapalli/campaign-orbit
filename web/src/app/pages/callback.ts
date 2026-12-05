import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { SessionService } from '../core/session';

@Component({
  selector: 'app-callback',
  template: `<p class="pad">{{ message() }}</p>`,
  styles: `.pad { padding: 2rem; }`,
})
export class CallbackComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);
  readonly message = signal('Signing you in…');

  async ngOnInit(): Promise<void> {
    const code = this.route.snapshot.queryParamMap.get('code') ?? '';
    const state = this.route.snapshot.queryParamMap.get('state') ?? '';
    try {
      await this.session.finishProvider(code, state);
      await this.router.navigateByUrl('/');
    } catch (err) {
      this.message.set(err instanceof Error ? err.message : 'Sign-in failed.');
    }
  }
}
