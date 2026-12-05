import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { PERSONAS, personaName } from '../core/personas';
import { SessionService } from '../core/session';

interface Company {
  name: string;
  timeZone: string;
  currencyCode: string;
  campaignsRequireApproval: boolean;
  defaultFormHeading: string | null;
}

interface Person {
  id: string;
  name: string;
  email: string;
  role: string;
  teamId: string | null;
  territoryLabel: string | null;
  status: string;
}

interface TeamRow {
  id: string;
  name: string;
}

interface ChannelRow {
  id: string;
  name: string;
  retired: boolean;
}

interface AuditRow {
  id: string;
  at: string;
  action: string;
  entityType: string;
  detail: string | null;
}

type SettingsTab = 'company' | 'team' | 'channels' | 'audit';

@Component({
  selector: 'app-settings',
  imports: [FormsModule],
  template: `
    <h2>Settings</h2>
    <div class="tabs" role="tablist">
      <button type="button" role="tab" [class.on]="tab() === 'company'" [attr.aria-selected]="tab() === 'company'" (click)="open('company')">Company</button>
      <button type="button" role="tab" [class.on]="tab() === 'team'" [attr.aria-selected]="tab() === 'team'" (click)="open('team')">Team</button>
      @if (admin()) {
        <button type="button" role="tab" [class.on]="tab() === 'channels'" [attr.aria-selected]="tab() === 'channels'" (click)="open('channels')">Channels</button>
      }
      @if (canAudit()) {
        <button type="button" role="tab" [class.on]="tab() === 'audit'" [attr.aria-selected]="tab() === 'audit'" (click)="open('audit')">Audit</button>
      }
    </div>
    @if (error()) { <p class="page-error">{{ error() }}</p> }
    @if (message()) { <p class="ok">{{ message() }}</p> }

    @if (tab() === 'company') {
      @if (company()) {
        @if (admin()) {
          <form class="stack" (ngSubmit)="saveCompany()">
            <label>Display name <input [(ngModel)]="companyName" name="companyName" required /></label>
            <label>Time zone <input [(ngModel)]="timeZone" name="timeZone" required /></label>
            <label>Currency <input [(ngModel)]="currency" name="currency" maxlength="3" required /></label>
            <label class="check"><input type="checkbox" [(ngModel)]="approval" name="approval" /> Campaigns require approval before they become active</label>
            <label>Default public form heading <input [(ngModel)]="heading" name="heading" /></label>
            <button type="submit">Save company</button>
          </form>
        } @else {
          <p>{{ company()!.name }} · {{ company()!.currencyCode }} · {{ company()!.timeZone }}</p>
        }
      }
    }

    @if (tab() === 'team') {
      <p class="lede">A team groups people so a manager can filter “my team”. A person is on at most one team. The team does not grant rights. Rights come from the role.</p>
      <h3>Roles and responsibilities</h3>
      <div class="roles">
        @for (persona of personas; track persona.role) {
          <article [class.mine]="session.user()?.role === persona.role">
            <header>
              <h4>{{ persona.name }}</h4>
              @if (session.user()?.role === persona.role) { <span class="you">Your role</span> }
            </header>
            <p>{{ persona.summary }}</p>
            <ul>
              @for (duty of persona.duties; track duty) { <li>{{ duty }}</li> }
            </ul>
          </article>
        }
      </div>

      @if (admin()) {
        <h3>People</h3>
        <form class="row" (ngSubmit)="invite()">
          <input [(ngModel)]="inviteName" name="inviteName" placeholder="Name" required />
          <input [(ngModel)]="inviteEmail" name="inviteEmail" placeholder="Email" type="email" required />
          <select [(ngModel)]="inviteRole" name="inviteRole">
            @for (persona of personas; track persona.role) {
              <option [value]="persona.role">{{ persona.name }}</option>
            }
          </select>
          <select [(ngModel)]="inviteTeam" name="inviteTeam">
            <option value="">No team</option>
            @for (team of teams(); track team.id) {
              <option [value]="team.id">{{ team.name }}</option>
            }
          </select>
          <input [(ngModel)]="inviteTerritory" name="inviteTerritory" placeholder="Territory" />
          <button type="submit">Invite</button>
        </form>
        <table>
          <thead>
            <tr><th>Name</th><th>Email</th><th>Role</th><th>Team</th><th>Status</th><th></th></tr>
          </thead>
          <tbody>
            @for (person of people(); track person.id) {
              <tr>
                <td>{{ person.name }}</td>
                <td>{{ person.email }}</td>
                <td>
                  <select [ngModel]="person.role" (ngModelChange)="changeRole(person, $event)" [name]="'role-' + person.id">
                    @for (persona of personas; track persona.role) {
                      <option [value]="persona.role">{{ persona.name }}</option>
                    }
                  </select>
                </td>
                <td>{{ teamName(person.teamId) }}</td>
                <td>{{ person.status }}</td>
                <td>
                  @if (person.status === 'ACTIVE' && person.id !== session.user()?.id) {
                    <button type="button" class="quiet" (click)="disable(person)">Disable</button>
                  }
                </td>
              </tr>
            }
          </tbody>
        </table>

        <h3>Teams</h3>
        <form class="row" (ngSubmit)="addTeam()">
          <input [(ngModel)]="teamNameInput" name="teamName" placeholder="Team name" required />
          <button type="submit">Add team</button>
        </form>
        @if (!teams().length) { <p class="lede">No teams yet.</p> }
        <ul class="teams">
          @for (team of teams(); track team.id) {
            <li>
              <span>{{ team.name }}</span>
              <span class="count">{{ memberCount(team.id) }}</span>
              <button type="button" class="quiet" (click)="removeTeam(team)">Delete</button>
            </li>
          }
        </ul>
      }
    }

    @if (tab() === 'channels' && admin()) {
      <p class="lede">Channels are the shared vocabulary for activities. A retired channel stays on old activities and leaves the picker.</p>
      <form class="row" (ngSubmit)="addChannel()">
        <input [(ngModel)]="channelName" name="channelName" placeholder="Channel name" required />
        <button type="submit">Add channel</button>
      </form>
      <ul class="teams">
        @for (channel of channels(); track channel.id) {
          <li>
            <span [class.retired]="channel.retired">{{ channel.name }}</span>
            <button type="button" class="quiet" (click)="retire(channel)">{{ channel.retired ? 'Restore' : 'Retire' }}</button>
          </li>
        }
      </ul>
    }

    @if (tab() === 'audit' && canAudit()) {
      <table>
        <thead><tr><th>When</th><th>Action</th><th>Record</th></tr></thead>
        <tbody>
          @for (event of audit(); track event.id) {
            <tr>
              <td>{{ event.at }}</td>
              <td>{{ event.action }}</td>
              <td>{{ event.entityType }}</td>
            </tr>
          }
        </tbody>
      </table>
      @if (!audit().length) { <p class="lede">No audit events.</p> }
    }
  `,
  styles: `
    h2 { margin: 0 0 0.8rem; }
    h3 { margin: 1.4rem 0 0.6rem; }
    .tabs { display: flex; gap: 0.35rem; margin-bottom: 1rem; }
    .tabs button { background: transparent; color: #526072; border-color: transparent; }
    .tabs button.on { background: #fff; color: #1f4b99; border-color: #d7dee7; }
    .lede { color: #526072; max-width: 68ch; }
    .ok { color: #0f6b45; }
    .roles { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 0.8rem; }
    article { background: #fff; border: 1px solid #d7dee7; border-radius: 12px; padding: 0.9rem 1rem; }
    article.mine { border-color: #1f4b99; box-shadow: inset 0 0 0 1px #1f4b99; }
    article header { display: flex; align-items: baseline; justify-content: space-between; gap: 0.5rem; }
    article h4 { margin: 0; }
    article p { color: #526072; }
    article ul { margin: 0.4rem 0 0; padding-left: 1.1rem; }
    article li { margin: 0.25rem 0; }
    .you { font-size: 0.75rem; font-weight: 700; color: #1f4b99; }
    .stack, .row { display: flex; gap: 0.5rem; flex-wrap: wrap; align-items: end; }
    .stack { flex-direction: column; align-items: stretch; max-width: 420px; }
    label { display: flex; flex-direction: column; gap: 0.25rem; font-size: 0.85rem; color: #526072; }
    label.check { flex-direction: row; align-items: center; color: #142033; }
    table { width: 100%; border-collapse: collapse; background: #fff; margin-top: 0.8rem; }
    th, td { text-align: left; padding: 0.45rem 0.55rem; border-bottom: 1px solid #e4eaf0; font-size: 0.9rem; }
    .teams { list-style: none; padding: 0; margin: 0.6rem 0 0; max-width: 520px; }
    .teams li { display: flex; align-items: center; gap: 0.75rem; padding: 0.4rem 0; border-bottom: 1px solid #e4eaf0; }
    .teams li span:first-child { flex: 1; }
    .count { color: #526072; font-size: 0.85rem; }
    .retired { color: #526072; text-decoration: line-through; }
    button.quiet { background: transparent; color: #1f4b99; border-color: #c5ced8; }
  `,
})
export class SettingsComponent implements OnInit {
  readonly session = inject(SessionService);
  readonly personas = PERSONAS;
  readonly tab = signal<SettingsTab>('team');
  readonly company = signal<Company | null>(null);
  readonly people = signal<Person[]>([]);
  readonly teams = signal<TeamRow[]>([]);
  readonly channels = signal<ChannelRow[]>([]);
  readonly audit = signal<AuditRow[]>([]);
  readonly error = signal('');
  readonly message = signal('');

  companyName = '';
  timeZone = '';
  currency = '';
  approval = false;
  heading = '';
  inviteName = '';
  inviteEmail = '';
  inviteRole = 'CONTRIBUTOR';
  inviteTeam = '';
  inviteTerritory = '';
  teamNameInput = '';
  channelName = '';

  async ngOnInit(): Promise<void> {
    await this.open('team');
  }

  admin(): boolean {
    return this.session.user()?.role === 'ADMIN';
  }

  canAudit(): boolean {
    const role = this.session.user()?.role;
    return role === 'ADMIN' || role === 'VIEWER';
  }

  teamName(id: string | null): string {
    if (!id) return '—';
    return this.teams().find((team) => team.id === id)?.name ?? '—';
  }

  memberCount(id: string): string {
    const count = this.people().filter((person) => person.teamId === id).length;
    return count === 1 ? '1 person' : `${count} people`;
  }

  async open(tab: SettingsTab): Promise<void> {
    this.tab.set(tab);
    this.error.set('');
    this.message.set('');
    try {
      if (tab === 'company' || !this.company()) await this.loadCompany();
      if (tab === 'team' && this.admin()) await this.loadDirectory();
      if (tab === 'channels') await this.loadChannels();
      if (tab === 'audit') await this.loadAudit();
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Settings could not be loaded.');
    }
  }

  async saveCompany(): Promise<void> {
    this.message.set('');
    try {
      const saved = await this.session.read<Company>('/api/v1/company', {
        method: 'PUT',
        body: JSON.stringify({
          name: this.companyName,
          timeZone: this.timeZone,
          currencyCode: this.currency,
          campaignsRequireApproval: this.approval,
          defaultFormHeading: this.heading,
        }),
      });
      this.applyCompany(saved);
      this.message.set('Company saved.');
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Company could not be saved.');
    }
  }

  async invite(): Promise<void> {
    this.message.set('');
    this.error.set('');
    try {
      const body: Record<string, string> = {
        name: this.inviteName,
        email: this.inviteEmail,
        role: this.inviteRole,
      };
      if (this.inviteTeam) body['teamId'] = this.inviteTeam;
      if (this.inviteTerritory) body['territoryLabel'] = this.inviteTerritory;
      await this.session.read('/api/v1/users', {
        method: 'POST',
        body: JSON.stringify(body),
      });
      this.message.set('Invited ' + this.inviteEmail + ' as ' + personaName(this.inviteRole) + '.');
      this.inviteName = '';
      this.inviteEmail = '';
      this.inviteTerritory = '';
      await this.loadDirectory();
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Could not invite that person.');
    }
  }

  async changeRole(person: Person, role: string): Promise<void> {
    if (role === person.role) return;
    this.error.set('');
    try {
      await this.session.read('/api/v1/users/' + person.id, {
        method: 'PATCH',
        body: JSON.stringify({ role }),
      });
      this.message.set(person.name + ' is now ' + personaName(role) + '.');
      await this.loadDirectory();
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Role could not be changed.');
    }
  }

  async disable(person: Person): Promise<void> {
    this.error.set('');
    try {
      await this.session.read('/api/v1/users/' + person.id, {
        method: 'PATCH',
        body: JSON.stringify({ status: 'DISABLED' }),
      });
      this.message.set(person.name + ' is disabled and signed out.');
      await this.loadDirectory();
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'That person could not be disabled.');
    }
  }

  async addTeam(): Promise<void> {
    this.error.set('');
    try {
      await this.session.read('/api/v1/teams', {
        method: 'POST',
        body: JSON.stringify({ name: this.teamNameInput }),
      });
      this.teamNameInput = '';
      this.message.set('Team added.');
      await this.loadDirectory();
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Team could not be added.');
    }
  }

  async removeTeam(team: TeamRow): Promise<void> {
    this.error.set('');
    try {
      await this.session.read('/api/v1/teams/' + team.id, { method: 'DELETE' });
      this.message.set(team.name + ' deleted.');
      await this.loadDirectory();
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Team could not be deleted.');
    }
  }

  async addChannel(): Promise<void> {
    this.error.set('');
    try {
      await this.session.read('/api/v1/channels', {
        method: 'POST',
        body: JSON.stringify({ name: this.channelName }),
      });
      this.channelName = '';
      this.message.set('Channel added.');
      await this.loadChannels();
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Channel could not be added.');
    }
  }

  async retire(channel: ChannelRow): Promise<void> {
    this.error.set('');
    try {
      await this.session.read('/api/v1/channels/' + channel.id, {
        method: 'PATCH',
        body: JSON.stringify({ retired: !channel.retired }),
      });
      await this.loadChannels();
    } catch (err) {
      this.error.set(err instanceof Error ? err.message : 'Channel could not be updated.');
    }
  }

  private async loadCompany(): Promise<void> {
    const company = await this.session.read<Company>('/api/v1/company');
    this.applyCompany(company);
  }

  private applyCompany(company: Company): void {
    this.company.set(company);
    this.companyName = company.name;
    this.timeZone = company.timeZone;
    this.currency = company.currencyCode;
    this.approval = company.campaignsRequireApproval;
    this.heading = company.defaultFormHeading ?? '';
  }

  private async loadDirectory(): Promise<void> {
    const [people, teams] = await Promise.all([
      this.session.read<Person[]>('/api/v1/users'),
      this.session.read<TeamRow[]>('/api/v1/teams'),
    ]);
    this.people.set(people);
    this.teams.set(teams);
  }

  private async loadChannels(): Promise<void> {
    this.channels.set(await this.session.read<ChannelRow[]>('/api/v1/channels'));
  }

  private async loadAudit(): Promise<void> {
    const page = await this.session.read<{ items: AuditRow[] }>('/api/v1/audit?size=50');
    this.audit.set(page.items ?? []);
  }
}
