CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE FUNCTION set_updated_at() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$;
REVOKE ALL ON FUNCTION set_updated_at() FROM PUBLIC;

CREATE TABLE addresses (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name         text,
    line1        text,
    line2        text,
    city         text,
    region_code  text NOT NULL CHECK (char_length(region_code) BETWEEN 1 AND 3),
    postal_code  text NOT NULL CHECK (btrim(postal_code) <> ''),
    country_code text NOT NULL DEFAULT 'US'
                 CHECK (char_length(country_code) = 2 AND country_code = upper(country_code)),
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE academic_institutions (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name       text NOT NULL CHECK (btrim(name) <> ''),
    address_id uuid REFERENCES addresses ON DELETE SET NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX unique_institution_names ON academic_institutions (lower(name));
CREATE INDEX ON academic_institutions (address_id);

CREATE TABLE academic_terms (
    id                      uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    academic_institution_id uuid NOT NULL REFERENCES academic_institutions ON DELETE RESTRICT,
    season                  text NOT NULL CHECK (season IN ('fall', 'winter', 'spring', 'summer')),
    year                    smallint NOT NULL,
    code                    text NOT NULL CHECK (char_length(code) BETWEEN 1 AND 4),
    start_date              date NOT NULL,
    end_date                date NOT NULL,
    created_at              timestamptz NOT NULL DEFAULT now(),
    updated_at              timestamptz NOT NULL DEFAULT now(),
    UNIQUE (academic_institution_id, year, season),
    CONSTRAINT end_date_valid CHECK (end_date >= start_date)
);
COMMENT ON TABLE academic_terms IS
    'Date groups for academic calendar aligned fields. Filled to our best effort back to 2015. Where it was not possible to find an exact term-start date, the start of the month is used.';

CREATE TABLE volunteers (
    id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name     text NOT NULL CHECK (btrim(first_name) <> ''),
    last_name      text NOT NULL CHECK (btrim(last_name) <> ''),
    preferred_name text,
    type           text NOT NULL DEFAULT 'student' CHECK (type IN ('student', 'alumni', 'community')),
    status         text NOT NULL DEFAULT 'active'
                   CHECK (status IN ('active', 'inactive', 'hiatus', 'suspended', 'unknown')),
    source         text NOT NULL CHECK (source IN ('imported', 'registered')),
    notes          text,
    created_at     timestamptz NOT NULL DEFAULT now(),
    updated_at     timestamptz NOT NULL DEFAULT now(),
    deleted_at     timestamptz
);

CREATE TABLE volunteer_emails (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    volunteer_id uuid NOT NULL REFERENCES volunteers ON DELETE CASCADE,
    email        text NOT NULL UNIQUE CHECK (email <> '' AND email = lower(btrim(email))),
    type         text NOT NULL CHECK (type IN ('personal', 'school', 'org')),
    is_primary   boolean NOT NULL DEFAULT false,
    source       text NOT NULL CHECK (source IN ('imported', 'registered')),
    verified_at  timestamptz,
    verified_by  uuid REFERENCES volunteers ON DELETE SET NULL,
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT primary_personal_valid CHECK (NOT is_primary OR type = 'personal' OR source = 'imported'),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL)
);
CREATE INDEX ON volunteer_emails (volunteer_id);
CREATE INDEX ON volunteer_emails (verified_by);
CREATE UNIQUE INDEX one_primary_email_per_volunteer ON volunteer_emails (volunteer_id) WHERE is_primary;

CREATE TABLE volunteer_accounts (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    volunteer_id uuid NOT NULL REFERENCES volunteers ON DELETE CASCADE,
    provider     text NOT NULL
                 CHECK (provider IN ('slack', 'google', 'notion', 'github', 'linkedin', 'website')),
    external_id  text NOT NULL CHECK (btrim(external_id) <> ''),
    source       text NOT NULL CHECK (source IN ('imported', 'registered')),
    verified_at  timestamptz,
    verified_by  uuid REFERENCES volunteers ON DELETE SET NULL,
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    UNIQUE (provider, external_id),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL)
);
CREATE INDEX ON volunteer_accounts (volunteer_id);
CREATE INDEX ON volunteer_accounts (verified_by);

CREATE TABLE academic_profiles (
    id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    volunteer_id       uuid NOT NULL REFERENCES volunteers ON DELETE CASCADE,
    graduation_term_id uuid REFERENCES academic_terms ON DELETE RESTRICT,
    major              text NOT NULL CHECK (btrim(major) <> ''),
    degree_type        text NOT NULL CHECK (btrim(degree_type) <> ''),
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    UNIQUE NULLS NOT DISTINCT (volunteer_id, graduation_term_id, major, degree_type)
);
CREATE INDEX ON academic_profiles (graduation_term_id);
COMMENT ON COLUMN academic_profiles.major IS
    'Instead of a lookup table, use this field to dynamically build autocomplete as it is populated.';
COMMENT ON COLUMN academic_profiles.degree_type IS
    'Instead of a lookup table, use this field to dynamically build autocomplete as it is populated.';

CREATE TABLE professional_profiles (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    volunteer_id uuid NOT NULL REFERENCES volunteers ON DELETE CASCADE,
    employer     text NOT NULL CHECK (btrim(employer) <> ''),
    job_title    text NOT NULL CHECK (btrim(job_title) <> ''),
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    UNIQUE (volunteer_id, employer, job_title)
);

CREATE TABLE chapters (
    id                      uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    academic_institution_id uuid NOT NULL REFERENCES academic_institutions ON DELETE RESTRICT,
    name                    text NOT NULL CHECK (btrim(name) <> ''),
    code                    text NOT NULL CHECK (btrim(code) <> '' AND code = lower(code)),
    status                  text NOT NULL DEFAULT 'active'
                            CHECK (status IN ('active', 'inactive', 'pending', 'supported', 'suspended')),
    website                 text CHECK (website ~* '^https?://'),
    email                   text,
    founded_on              date,
    notes                   text,
    created_at              timestamptz NOT NULL DEFAULT now(),
    updated_at              timestamptz NOT NULL DEFAULT now(),
    deleted_at              timestamptz
);
CREATE INDEX ON chapters (academic_institution_id);
CREATE UNIQUE INDEX unique_chapter_names ON chapters (lower(name)) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX unique_chapter_codes ON chapters (code) WHERE deleted_at IS NULL;
COMMENT ON COLUMN chapters.founded_on IS
    'Day/month may be a placeholder (01-01) when only the year was known at migration.';

CREATE TABLE volunteer_memberships (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    volunteer_id uuid NOT NULL REFERENCES volunteers ON DELETE CASCADE,
    kind         text NOT NULL CHECK (kind IN ('chapter', 'central', 'community')),
    chapter_id   uuid REFERENCES chapters ON DELETE RESTRICT,
    start_date   date,
    end_date     date,
    source       text NOT NULL CHECK (source IN ('imported', 'registered')),
    verified_at  timestamptz,
    verified_by  uuid REFERENCES volunteers ON DELETE SET NULL,
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT kind_chapter_valid CHECK ((kind = 'chapter') = (chapter_id IS NOT NULL)),
    CONSTRAINT start_date_valid CHECK (start_date IS NOT NULL OR source = 'imported'),
    CONSTRAINT end_date_valid CHECK (end_date >= start_date),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL)
);
CREATE INDEX ON volunteer_memberships (volunteer_id);
CREATE INDEX ON volunteer_memberships (chapter_id);
CREATE INDEX ON volunteer_memberships (verified_by);
CREATE UNIQUE INDEX one_open_membership_per_kind ON volunteer_memberships (volunteer_id, kind)
    WHERE end_date IS NULL;

CREATE TABLE leadership_areas (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name       text NOT NULL CHECK (btrim(name) <> ''),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX unique_area_names ON leadership_areas (lower(name));
COMMENT ON TABLE leadership_areas IS
    'The lookup table for areas of responsibility for each leadership role. Roles can have any title, but each chapter must have someone handling all areas of responsibility.';

CREATE TABLE leadership_roles (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name       text NOT NULL CHECK (btrim(name) <> ''),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX unique_leadership_role_names ON leadership_roles (lower(name));

CREATE TABLE leadership_role_areas (
    leadership_role_id uuid NOT NULL REFERENCES leadership_roles ON DELETE CASCADE,
    leadership_area_id uuid NOT NULL REFERENCES leadership_areas ON DELETE CASCADE,
    PRIMARY KEY (leadership_role_id, leadership_area_id)
);
CREATE INDEX ON leadership_role_areas (leadership_area_id);

CREATE TABLE leadership_assignments (
    id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    volunteer_id       uuid NOT NULL REFERENCES volunteers ON DELETE RESTRICT,
    chapter_id         uuid NOT NULL REFERENCES chapters ON DELETE RESTRICT,
    leadership_role_id uuid NOT NULL REFERENCES leadership_roles ON DELETE RESTRICT,
    start_date         date NOT NULL,
    end_date           date,
    verified_at        timestamptz,
    verified_by        uuid REFERENCES volunteers ON DELETE SET NULL,
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT end_date_valid CHECK (end_date >= start_date),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL)
);
CREATE INDEX ON leadership_assignments (volunteer_id);
CREATE INDEX ON leadership_assignments (chapter_id);
CREATE INDEX ON leadership_assignments (leadership_role_id);
CREATE INDEX ON leadership_assignments (verified_by);
CREATE UNIQUE INDEX one_open_leadership_per_role
    ON leadership_assignments (volunteer_id, leadership_role_id, chapter_id) WHERE end_date IS NULL;

CREATE TABLE partners (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name        text NOT NULL CHECK (btrim(name) <> ''),
    description text,
    website     text CHECK (website ~* '^https?://'),
    email       text,
    ein         text,
    address_id  uuid REFERENCES addresses ON DELETE SET NULL,
    status      text NOT NULL CHECK (status IN ('active', 'inactive', 'suspended', 'unknown')),
    source      text NOT NULL CHECK (source IN ('imported', 'registered')),
    notes       text,
    verified_at timestamptz,
    verified_by uuid REFERENCES volunteers ON DELETE SET NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now(),
    deleted_at  timestamptz,
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL)
);
CREATE INDEX ON partners (address_id);
CREATE INDEX ON partners (verified_by);
CREATE UNIQUE INDEX unique_partner_names ON partners (lower(name)) WHERE deleted_at IS NULL;

CREATE TABLE partner_contacts (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    partner_id uuid NOT NULL REFERENCES partners ON DELETE CASCADE,
    first_name text NOT NULL CHECK (btrim(first_name) <> ''),
    last_name  text NOT NULL CHECK (btrim(last_name) <> ''),
    title      text NOT NULL CHECK (btrim(title) <> ''),
    email      text,
    phone      text,
    is_primary boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT partner_contacts_reachable CHECK (email IS NOT NULL OR phone IS NOT NULL)
);
CREATE INDEX ON partner_contacts (partner_id);
CREATE UNIQUE INDEX one_primary_contact_per_partner ON partner_contacts (partner_id) WHERE is_primary;

CREATE TABLE projects (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name        text NOT NULL CHECK (btrim(name) <> ''),
    description text,
    status      text NOT NULL DEFAULT 'draft'
                CHECK (status IN ('draft', 'approved', 'denied', 'unknown')),
    source      text NOT NULL CHECK (source IN ('imported', 'registered')),
    notes       text,
    verified_at timestamptz,
    verified_by uuid REFERENCES volunteers ON DELETE SET NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now(),
    deleted_at  timestamptz,
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL)
);
CREATE INDEX ON projects (verified_by);
CREATE UNIQUE INDEX unique_project_names ON projects (lower(name)) WHERE deleted_at IS NULL;

CREATE TABLE project_artifacts (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id uuid NOT NULL REFERENCES projects ON DELETE CASCADE,
    type       text NOT NULL CHECK (type IN ('code', 'design', 'prd', 'live', 'other')),
    link       text NOT NULL CHECK (link ~* '^https?://'),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ON project_artifacts (project_id);

CREATE TABLE project_engagements (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    chapter_id  uuid NOT NULL REFERENCES chapters ON DELETE RESTRICT,
    project_id  uuid REFERENCES projects ON DELETE RESTRICT,
    partner_id  uuid REFERENCES partners ON DELETE RESTRICT,
    status      text NOT NULL
                CHECK (status IN ('active', 'paused', 'completed', 'inactive', 'unknown')),
    start_date  date,
    end_date    date,
    source      text NOT NULL DEFAULT 'registered' CHECK (source IN ('imported', 'registered')),
    verified_at timestamptz,
    verified_by uuid REFERENCES volunteers ON DELETE SET NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT project_partner_valid CHECK (
        (project_id IS NOT NULL AND partner_id IS NOT NULL)
        OR (source = 'imported' AND (project_id IS NOT NULL OR partner_id IS NOT NULL))),
    CONSTRAINT start_date_valid CHECK (start_date IS NOT NULL OR source = 'imported'),
    CONSTRAINT end_date_valid CHECK (end_date >= start_date),
    CONSTRAINT status_end_date_valid CHECK (
        status = 'unknown' OR (status IN ('active', 'paused')) = (end_date IS NULL)),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL),
    CONSTRAINT no_overlapping_engagements EXCLUDE USING gist (
        chapter_id WITH =, project_id WITH =, daterange(start_date, end_date, '[]') WITH &&
    ) WHERE (start_date IS NOT NULL)
);
COMMENT ON TABLE project_engagements IS
    'Projects imported in may not have known start and end dates. We align the dates to academic terms as best we can.';
CREATE INDEX ON project_engagements (chapter_id);
CREATE INDEX ON project_engagements (project_id);
CREATE INDEX ON project_engagements (partner_id);
CREATE INDEX ON project_engagements (verified_by);

CREATE TABLE project_roles (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name       text NOT NULL CHECK (btrim(name) <> ''),
    is_lead    boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX unique_project_role_names ON project_roles (lower(name));

CREATE TABLE project_assignments (
    id                    uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    volunteer_id          uuid NOT NULL REFERENCES volunteers ON DELETE RESTRICT,
    project_engagement_id uuid NOT NULL REFERENCES project_engagements ON DELETE RESTRICT,
    project_role_id       uuid NOT NULL REFERENCES project_roles ON DELETE RESTRICT,
    start_date            date NOT NULL,
    end_date              date,
    verified_at           timestamptz,
    verified_by           uuid REFERENCES volunteers ON DELETE SET NULL,
    created_at            timestamptz NOT NULL DEFAULT now(),
    updated_at            timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT end_date_valid CHECK (end_date >= start_date),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL)
);
CREATE INDEX ON project_assignments (volunteer_id);
CREATE INDEX ON project_assignments (project_engagement_id);
CREATE INDEX ON project_assignments (project_role_id);
CREATE INDEX ON project_assignments (verified_by);
CREATE UNIQUE INDEX one_open_assignment_per_role
    ON project_assignments (volunteer_id, project_engagement_id, project_role_id) WHERE end_date IS NULL;

CREATE TRIGGER set_updated_at BEFORE UPDATE ON addresses FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON academic_institutions FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON academic_terms FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON volunteers FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON volunteer_emails FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON volunteer_accounts FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON academic_profiles FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON professional_profiles FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON chapters FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON volunteer_memberships FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON leadership_areas FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON leadership_roles FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON leadership_assignments FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON partners FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON partner_contacts FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON projects FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON project_artifacts FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON project_engagements FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON project_roles FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON project_assignments FOR EACH ROW EXECUTE FUNCTION set_updated_at();
