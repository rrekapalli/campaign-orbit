import { Component, inject, OnInit, signal } from '@angular/core';
import { SessionService } from '../core/session';

@Component({
  selector: 'app-notes',
  template: `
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
  async ngOnInit(): Promise<void> {
    const response = await this.session.api('/api/v1/notifications');
    this.notes.set(await response.json());
  }
}
