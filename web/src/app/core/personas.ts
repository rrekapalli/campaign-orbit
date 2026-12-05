export interface Persona {
  role: 'CONTRIBUTOR' | 'MANAGER' | 'VIEWER' | 'ADMIN';
  name: string;
  summary: string;
  duties: string[];
}

/** Desk names for the four roles in the feature specification. */
export const PERSONAS: Persona[] = [
  {
    role: 'CONTRIBUTOR',
    name: 'Sales Rep',
    summary: 'Works assigned campaigns and captures leads.',
    duties: [
      'Home shows only their own numbers.',
      'Reads campaigns they are assigned to.',
      'Creates and edits leads they captured, or leads that came from their link.',
      'Shares their tracking link and QR code on assigned active campaigns.',
      'Cannot change the company, users, teams, channels, or expenses, and cannot approve a campaign.',
    ],
  },
  {
    role: 'MANAGER',
    name: 'Campaign Manager',
    summary: 'Runs campaigns, activities, leads, and spend.',
    duties: [
      'Creates and edits campaigns, activities, and expenses.',
      'Sees every campaign and the full dashboard.',
      'Edits every lead.',
      'Approves a campaign when approval is required and they did not create it.',
      'Shares their own link and QR code.',
      'Cannot change the company profile, users, teams, or channels.',
    ],
  },
  {
    role: 'VIEWER',
    name: 'Project Sponsor',
    summary: 'Watches the portfolio, spend, and the audit trail.',
    duties: [
      'Reads every campaign, activity, lead, and expense.',
      'Sees the full dashboard.',
      'Reads the audit log.',
      'Cannot create or edit campaigns, leads, or expenses.',
      'Cannot approve a campaign or share a tracking link.',
    ],
  },
  {
    role: 'ADMIN',
    name: 'App Admin',
    summary: 'Owns the workspace, the people, and the channel list.',
    duties: [
      'Edits the company profile, users, teams, and channels.',
      'Does everything a campaign manager can do, including approval.',
      'Reads the audit log.',
      'Disables a user and revokes their sessions.',
      'May delete a lead that was entered by mistake. That deletion is audited.',
    ],
  },
];

export function personaName(role: string | undefined): string {
  return PERSONAS.find((persona) => persona.role === role)?.name ?? role ?? '';
}
