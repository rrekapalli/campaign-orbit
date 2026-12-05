import { Component, inject, OnInit, signal } from '@angular/core';
import { SessionService } from '../core/session';

@Component({
  selector: 'app-notes',
  template: `
    @if (error()) { <p class="page-error">{{ error() }}</p> }
    <ul>
      @for (note of notes(); track note.id) {
        <li>{{ note.title }}</li>
      } @empty { <li>No alerts.</li> }
    </ul>
  `,
})
export class NotesComponent implements OnInit {
  private readonly session = inject(SessionService);
  readonly notes = signal<Array<{ id: string; title: string }>>([]);
  readonly error = signal('');
  async ngOnInit(): Promise<void> {
    try {
      const body = await this.session.read<unknown>('/api/v1/notifications');
      this.notes.set(Array.isArray(body) ? body : []);
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Alerts could not be loaded.');
    }
  }
}
