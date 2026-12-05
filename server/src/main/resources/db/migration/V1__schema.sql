CREATE TABLE company (
  id uuid PRIMARY KEY,
  name varchar(200) NOT NULL,
  logo_path varchar(500),
  time_zone varchar(80) NOT NULL,
  currency_code char(3) NOT NULL,
  campaigns_require_approval boolean NOT NULL DEFAULT false,
  default_form_heading varchar(200)
);

CREATE TABLE team (
  id uuid PRIMARY KEY,
  name varchar(120) NOT NULL UNIQUE
);

CREATE TABLE app_user (
  id uuid PRIMARY KEY,
  name varchar(200) NOT NULL,
  email varchar(320) NOT NULL UNIQUE,
  password_hash varchar(200),
  role varchar(20) NOT NULL,
  team_id uuid REFERENCES team(id),
  territory_label varchar(120),
  status varchar(20) NOT NULL,
  must_change_password boolean NOT NULL DEFAULT false,
  created_at timestamptz NOT NULL
);

CREATE TABLE channel (
  id uuid PRIMARY KEY,
  name varchar(80) NOT NULL UNIQUE,
  retired boolean NOT NULL DEFAULT false
);

CREATE TABLE campaign (
  id uuid PRIMARY KEY,
  code varchar(40) NOT NULL UNIQUE,
  title varchar(200) NOT NULL,
  objective varchar(1000),
  offer_title varchar(200),
  offer_text varchar(4000),
  audience_note varchar(1000),
  geography_note varchar(500),
  channel_id uuid REFERENCES channel(id),
  starts_on date NOT NULL,
  ends_on date NOT NULL,
  budget_amount numeric(14,2) NOT NULL DEFAULT 0,
  destination_type varchar(20) NOT NULL,
  external_url varchar(1000),
  owner_user_id uuid NOT NULL REFERENCES app_user(id),
  status varchar(20) NOT NULL,
  created_by uuid NOT NULL REFERENCES app_user(id),
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL
);

CREATE TABLE activity (
  id uuid PRIMARY KEY,
  campaign_id uuid NOT NULL REFERENCES campaign(id),
  title varchar(200) NOT NULL,
  notes varchar(2000),
  channel_id uuid REFERENCES channel(id),
  assignee_user_id uuid NOT NULL REFERENCES app_user(id),
  due_on date,
  status varchar(20) NOT NULL,
  completion_note varchar(2000)
);

CREATE TABLE assignment (
  id uuid PRIMARY KEY,
  campaign_id uuid NOT NULL REFERENCES campaign(id),
  user_id uuid NOT NULL REFERENCES app_user(id),
  status varchar(20) NOT NULL,
  created_at timestamptz NOT NULL,
  UNIQUE (campaign_id, user_id)
);

CREATE TABLE tracking_link (
  id uuid PRIMARY KEY,
  assignment_id uuid NOT NULL REFERENCES assignment(id),
  token varchar(40) NOT NULL UNIQUE,
  status varchar(20) NOT NULL,
  created_at timestamptz NOT NULL
);

CREATE TABLE visit (
  id uuid PRIMARY KEY,
  tracking_link_id uuid NOT NULL REFERENCES tracking_link(id),
  visited_at timestamptz NOT NULL,
  user_agent_family varchar(40),
  ip_hash varchar(64),
  dedupe_key varchar(80)
);
CREATE INDEX visit_link_time ON visit (tracking_link_id, visited_at);

CREATE TABLE lead (
  id uuid PRIMARY KEY,
  campaign_id uuid NOT NULL REFERENCES campaign(id),
  tracking_link_id uuid REFERENCES tracking_link(id),
  captured_by_user_id uuid REFERENCES app_user(id),
  owner_user_id uuid NOT NULL REFERENCES app_user(id),
  name varchar(200) NOT NULL,
  phone varchar(40),
  email varchar(320),
  note varchar(2000),
  status varchar(20) NOT NULL,
  won_amount numeric(14,2),
  won_on date,
  external_ref varchar(120),
  lost_reason varchar(500),
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL
);
CREATE INDEX lead_campaign_created ON lead (campaign_id, created_at);
CREATE INDEX lead_owner_created ON lead (owner_user_id, created_at);

CREATE TABLE expense (
  id uuid PRIMARY KEY,
  campaign_id uuid NOT NULL REFERENCES campaign(id),
  spent_on date NOT NULL,
  amount numeric(14,2) NOT NULL,
  category varchar(20) NOT NULL,
  note varchar(500),
  entered_by uuid NOT NULL REFERENCES app_user(id),
  created_at timestamptz NOT NULL
);

CREATE TABLE notification (
  id uuid PRIMARY KEY,
  user_id uuid NOT NULL REFERENCES app_user(id),
  title varchar(300) NOT NULL,
  record_path varchar(300) NOT NULL,
  read_at timestamptz,
  created_at timestamptz NOT NULL
);
CREATE INDEX notification_user_created ON notification (user_id, created_at DESC);

CREATE TABLE audit_event (
  id uuid PRIMARY KEY,
  at timestamptz NOT NULL,
  actor_user_id uuid,
  action varchar(80) NOT NULL,
  entity_type varchar(40) NOT NULL,
  entity_id uuid NOT NULL,
  detail text
);
CREATE INDEX audit_entity ON audit_event (entity_type, entity_id, at);

CREATE TABLE access_token (
  id uuid PRIMARY KEY,
  user_id uuid NOT NULL REFERENCES app_user(id),
  token_hash varchar(64) NOT NULL UNIQUE,
  expires_at timestamptz NOT NULL,
  last_used_at timestamptz NOT NULL,
  created_at timestamptz NOT NULL
);

CREATE TABLE password_reset_token (
  id uuid PRIMARY KEY,
  user_id uuid NOT NULL REFERENCES app_user(id),
  token_hash varchar(64) NOT NULL,
  expires_at timestamptz NOT NULL,
  used_at timestamptz
);
