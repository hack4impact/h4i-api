CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE FUNCTION set_updated_at() RETURNS trigger LANGUAGE plpgsql AS $$BEGIN
	NEW.updated_at = now();
	RETURN NEW;
END;$$;

CREATE TABLE addresses (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    country_code text NOT NULL DEFAULT 'US',
    region_code  text NOT NULL,
    postal_code  text NOT NULL,
    line1        text,
    line2        text,
    city         text,
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    name         text,
    CONSTRAINT country_length_valid CHECK (char_length(country_code) = 2),
    CONSTRAINT country_upper CHECK (country_code = upper(country_code)),
    CONSTRAINT region_length_valid CHECK (char_length(region_code) BETWEEN 1 AND 3)
);

CREATE TABLE academic_institutions (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    name       text NOT NULL,
    address_id uuid REFERENCES addresses ON DELETE SET NULL,
    CONSTRAINT unique_academic_institutions UNIQUE (name)
);
CREATE INDEX idx_academic_institutions_address_id ON academic_institutions (address_id);

CREATE TABLE academic_terms (
    id                      uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at              timestamptz NOT NULL DEFAULT now(),
    start_date              date NOT NULL,
    end_date                date NOT NULL,
    academic_institution_id uuid NOT NULL REFERENCES academic_institutions ON DELETE RESTRICT,
    season                  text NOT NULL,
    year                    smallint NOT NULL,
    code                    text NOT NULL,
    CONSTRAINT code_length_valid CHECK (char_length(code) BETWEEN 1 AND 4),
    CONSTRAINT end_date_valid CHECK (end_date >= start_date),
    CONSTRAINT season_valid CHECK (season IN ('fall', 'winter', 'spring', 'summer')),
    CONSTRAINT unique_terms UNIQUE (academic_institution_id, year, season)
);
COMMENT ON TABLE academic_terms IS
    'Date groups for academic calendar aligned fields. Filled to our best effort back to 2015. Where it was not possible to find an exact term-start date, the start of the month is used.';

CREATE TABLE volunteers (
    id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at     timestamptz NOT NULL DEFAULT now(),
    updated_at     timestamptz NOT NULL DEFAULT now(),
    deleted_at     timestamptz,
    first_name     text NOT NULL,
    last_name      text NOT NULL,
    status         text NOT NULL DEFAULT 'active',
    notes          text,
    type           text NOT NULL DEFAULT 'student',
    preferred_name text,
    source         text NOT NULL,
    CONSTRAINT source_valid CHECK (source IN ('imported', 'registered')),
    CONSTRAINT status_valid CHECK (status IN ('active', 'inactive', 'hiatus', 'suspended', 'unknown')),
    CONSTRAINT type_valid CHECK (type IN ('student', 'alumni', 'community'))
);

CREATE TABLE volunteer_emails (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    volunteer_id uuid NOT NULL REFERENCES volunteers ON DELETE CASCADE,
    email        text NOT NULL,
    type         text NOT NULL,
    is_primary   boolean NOT NULL DEFAULT false,
    verified_at  timestamptz,
    verified_by  uuid REFERENCES volunteers ON DELETE SET NULL,
    source       text NOT NULL,
    CONSTRAINT email_normalized CHECK (email = lower(btrim(email))),
    CONSTRAINT primary_personal_valid CHECK (NOT is_primary OR type = 'personal' OR source = 'imported'),
    CONSTRAINT source_valid CHECK (source IN ('imported', 'registered')),
    CONSTRAINT type_valid CHECK (type IN ('personal', 'school', 'org')),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL),
    CONSTRAINT unique_emails UNIQUE (email)
);
CREATE INDEX idx_volunteer_emails_verified_by ON volunteer_emails (verified_by);
CREATE INDEX idx_volunteer_emails_volunteer_id ON volunteer_emails (volunteer_id);
CREATE UNIQUE INDEX one_primary_email_per_volunteer ON volunteer_emails (volunteer_id) WHERE is_primary;

CREATE TABLE volunteer_accounts (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    provider     text NOT NULL,
    volunteer_id uuid NOT NULL REFERENCES volunteers ON DELETE CASCADE,
    external_id  text NOT NULL,
    verified_at  timestamptz,
    verified_by  uuid REFERENCES volunteers ON DELETE SET NULL,
    source       text NOT NULL,
    CONSTRAINT provider_valid CHECK (provider IN ('slack', 'google', 'notion', 'github', 'linkedin', 'website')),
    CONSTRAINT source_valid CHECK (source IN ('imported', 'registered')),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL),
    CONSTRAINT unique_accounts UNIQUE (provider, external_id)
);
CREATE INDEX idx_volunteer_accounts_verified_by ON volunteer_accounts (verified_by);
CREATE INDEX idx_volunteer_accounts_volunteer_id ON volunteer_accounts (volunteer_id);

CREATE TABLE academic_profiles (
    id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    volunteer_id       uuid NOT NULL REFERENCES volunteers ON DELETE CASCADE,
    graduation_term_id uuid REFERENCES academic_terms ON DELETE RESTRICT,
    major              text NOT NULL,
    degree_type        text NOT NULL,
    CONSTRAINT unique_academic_profiles UNIQUE NULLS NOT DISTINCT (volunteer_id, graduation_term_id, major, degree_type)
);
CREATE INDEX idx_academic_profiles_graduation_term_id ON academic_profiles (graduation_term_id);
COMMENT ON COLUMN academic_profiles.major IS
    'Instead of a lookup table, use this field to dynamically build autocomplete as it is populated.';
COMMENT ON COLUMN academic_profiles.degree_type IS
    'Instead of a lookup table, use this field to dynamically build autocomplete as it is populated.';

CREATE TABLE professional_profiles (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    volunteer_id uuid NOT NULL REFERENCES volunteers ON DELETE CASCADE,
    employer     text NOT NULL,
    job_title    text NOT NULL,
    CONSTRAINT unique_professional_profiles UNIQUE (volunteer_id, employer, job_title)
);

CREATE TABLE chapters (
    id                      uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at              timestamptz NOT NULL DEFAULT now(),
    updated_at              timestamptz NOT NULL DEFAULT now(),
    deleted_at              timestamptz,
    name                    text NOT NULL,
    website                 text,
    email                   text,
    status                  text NOT NULL DEFAULT 'active',
    founded_on              date,
    notes                   text,
    code                    text NOT NULL,
    academic_institution_id uuid NOT NULL REFERENCES academic_institutions ON DELETE RESTRICT,
    CONSTRAINT code_lower CHECK (code = lower(code)),
    CONSTRAINT status_valid CHECK (status IN ('active', 'inactive', 'pending', 'supported', 'suspended')),
    CONSTRAINT website_http_valid CHECK (website IS NULL OR website ~* '^https?://')
);
CREATE INDEX idx_chapters_academic_institution_id ON chapters (academic_institution_id);
CREATE UNIQUE INDEX unique_chapter_codes ON chapters (code) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX unique_chapter_names ON chapters (name) WHERE deleted_at IS NULL;
COMMENT ON COLUMN chapters.founded_on IS
    'Day/month may be a placeholder (01-01) when only the year was known at migration.';

CREATE TABLE volunteer_memberships (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    chapter_id   uuid REFERENCES chapters ON DELETE RESTRICT,
    volunteer_id uuid NOT NULL REFERENCES volunteers ON DELETE CASCADE,
    start_date   date,
    end_date     date,
    kind         text NOT NULL,
    verified_at  timestamptz,
    verified_by  uuid REFERENCES volunteers ON DELETE SET NULL,
    source       text NOT NULL,
    CONSTRAINT end_date_valid CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT kind_chapter_valid CHECK (
        (kind = 'chapter' AND chapter_id IS NOT NULL)
        OR (kind IN ('central', 'community') AND chapter_id IS NULL)
    ),
    CONSTRAINT source_valid CHECK (source IN ('imported', 'registered')),
    CONSTRAINT start_date_valid CHECK (start_date IS NOT NULL OR source = 'imported'),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL)
);
CREATE INDEX idx_volunteer_memberships_chapter_id ON volunteer_memberships (chapter_id);
CREATE INDEX idx_volunteer_memberships_verified_by ON volunteer_memberships (verified_by);
CREATE INDEX idx_volunteer_memberships_volunteer_id ON volunteer_memberships (volunteer_id);
CREATE UNIQUE INDEX one_open_membership_per_kind ON volunteer_memberships (volunteer_id, kind)
    WHERE end_date IS NULL;

CREATE TABLE leadership_areas (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    name       text NOT NULL,
    CONSTRAINT unique_areas UNIQUE (name)
);
COMMENT ON TABLE leadership_areas IS
    'The lookup table for areas of responsibility for each leadership role. Roles can have any title, but must each chapter must have someone handling all areas of responsibility.';

CREATE TABLE leadership_roles (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    name       text NOT NULL
);

CREATE TABLE leadership_role_areas (
    leadership_role_id uuid NOT NULL REFERENCES leadership_roles ON DELETE CASCADE,
    leadership_area_id uuid NOT NULL REFERENCES leadership_areas ON DELETE CASCADE,
    PRIMARY KEY (leadership_role_id, leadership_area_id)
);
CREATE INDEX idx_leadership_role_areas_leadership_area_id ON leadership_role_areas (leadership_area_id);

CREATE TABLE leadership_assignments (
    id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    start_date         date NOT NULL,
    end_date           date,
    leadership_role_id uuid NOT NULL REFERENCES leadership_roles ON DELETE RESTRICT,
    chapter_id         uuid NOT NULL REFERENCES chapters ON DELETE RESTRICT,
    volunteer_id       uuid NOT NULL REFERENCES volunteers ON DELETE RESTRICT,
    verified_at        timestamptz,
    verified_by        uuid REFERENCES volunteers ON DELETE SET NULL,
    CONSTRAINT end_date_valid CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL)
);
CREATE INDEX idx_leadership_assignments_chapter_id ON leadership_assignments (chapter_id);
CREATE INDEX idx_leadership_assignments_leadership_role_id ON leadership_assignments (leadership_role_id);
CREATE INDEX idx_leadership_assignments_verified_by ON leadership_assignments (verified_by);
CREATE INDEX idx_leadership_assignments_volunteer_id ON leadership_assignments (volunteer_id);
CREATE UNIQUE INDEX one_open_leadership_per_role ON leadership_assignments (volunteer_id, leadership_role_id, chapter_id)
    WHERE end_date IS NULL;

CREATE TABLE partners (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now(),
    deleted_at  timestamptz,
    name        text NOT NULL,
    description text,
    website     text,
    email       text,
    ein         text,
    status      text NOT NULL,
    notes       text,
    address_id  uuid REFERENCES addresses ON DELETE SET NULL,
    source      text NOT NULL,
    verified_at timestamptz,
    verified_by uuid REFERENCES volunteers ON DELETE SET NULL,
    CONSTRAINT source_valid CHECK (source IN ('imported', 'registered')),
    CONSTRAINT status_valid CHECK (status IN ('active', 'inactive', 'suspended', 'unknown')),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL),
    CONSTRAINT website_http_valid CHECK (website IS NULL OR website ~* '^https?://')
);
CREATE INDEX idx_partners_address_id ON partners (address_id);
CREATE INDEX idx_partners_verified_by ON partners (verified_by);
CREATE UNIQUE INDEX unique_partner_names ON partners (name) WHERE deleted_at IS NULL;

CREATE TABLE partner_contacts (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    partner_id uuid NOT NULL REFERENCES partners ON DELETE CASCADE,
    first_name text NOT NULL,
    last_name  text NOT NULL,
    title      text NOT NULL,
    email      text,
    phone      text,
    is_primary boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT partner_contacts_reachable CHECK (email IS NOT NULL OR phone IS NOT NULL)
);
CREATE INDEX idx_partner_contacts_partner_id ON partner_contacts (partner_id);
CREATE UNIQUE INDEX one_primary_contact_per_partner ON partner_contacts (partner_id) WHERE is_primary;

CREATE TABLE projects (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now(),
    deleted_at  timestamptz,
    name        text NOT NULL,
    status      text NOT NULL DEFAULT 'draft',
    description text,
    notes       text,
    source      text NOT NULL,
    verified_at timestamptz,
    verified_by uuid REFERENCES volunteers ON DELETE SET NULL,
    CONSTRAINT source_valid CHECK (source IN ('imported', 'registered')),
    CONSTRAINT status_valid CHECK (status IN ('draft', 'approved', 'denied', 'unknown')),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL)
);
CREATE INDEX idx_projects_verified_by ON projects (verified_by);
CREATE UNIQUE INDEX unique_project_names ON projects (name) WHERE deleted_at IS NULL;

CREATE TABLE project_artifacts (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    project_id uuid NOT NULL REFERENCES projects ON DELETE CASCADE,
    link       text NOT NULL,
    type       text NOT NULL,
    CONSTRAINT link_http_valid CHECK (link ~* '^https?://'),
    CONSTRAINT type_valid CHECK (type IN ('code', 'design', 'prd', 'live', 'other'))
);
CREATE INDEX idx_project_artifacts_project_id ON project_artifacts (project_id);

CREATE TABLE project_engagements (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    chapter_id  uuid NOT NULL REFERENCES chapters ON DELETE RESTRICT,
    partner_id  uuid REFERENCES partners ON DELETE RESTRICT,
    project_id  uuid REFERENCES projects ON DELETE RESTRICT,
    status      text NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now(),
    start_date  date,
    end_date    date,
    verified_at timestamptz,
    verified_by uuid REFERENCES volunteers ON DELETE SET NULL,
    source      text NOT NULL DEFAULT 'registered',
    CONSTRAINT end_date_valid CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT project_partner_valid CHECK (
        (project_id IS NOT NULL AND partner_id IS NOT NULL)
        OR (source = 'imported' AND (project_id IS NOT NULL OR partner_id IS NOT NULL))
    ),
    CONSTRAINT source_valid CHECK (source IN ('imported', 'registered')),
    CONSTRAINT start_date_valid CHECK (start_date IS NOT NULL OR source = 'imported'),
    CONSTRAINT status_end_date_valid CHECK (
        status = 'unknown' OR (status IN ('active', 'paused')) = (end_date IS NULL)
    ),
    CONSTRAINT status_valid CHECK (status IN ('active', 'paused', 'completed', 'inactive', 'unknown')),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL),
    CONSTRAINT no_overlapping_engagements EXCLUDE USING gist (
        chapter_id WITH =, project_id WITH =, daterange(start_date, end_date, '[]') WITH &&
    ) WHERE (start_date IS NOT NULL)
);
CREATE INDEX idx_project_engagements_chapter_id ON project_engagements (chapter_id);
CREATE INDEX idx_project_engagements_partner_id ON project_engagements (partner_id);
CREATE INDEX idx_project_engagements_project_id ON project_engagements (project_id);
CREATE INDEX idx_project_engagements_verified_by ON project_engagements (verified_by);
COMMENT ON TABLE project_engagements IS
    'Projects imported in may not have known start and end dates. We align the dates to academic terms as best we can.';

CREATE TABLE project_roles (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at timestamptz NOT NULL DEFAULT now(),
    name       text NOT NULL,
    is_lead    boolean NOT NULL DEFAULT false,
    CONSTRAINT unique_names UNIQUE (name)
);

CREATE TABLE project_assignments (
    id                    uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    volunteer_id          uuid NOT NULL REFERENCES volunteers ON DELETE RESTRICT,
    project_engagement_id uuid NOT NULL REFERENCES project_engagements ON DELETE RESTRICT,
    created_at            timestamptz NOT NULL DEFAULT now(),
    updated_at            timestamptz NOT NULL DEFAULT now(),
    project_role_id       uuid NOT NULL REFERENCES project_roles ON DELETE RESTRICT,
    start_date            date NOT NULL,
    end_date              date,
    verified_at           timestamptz,
    verified_by           uuid REFERENCES volunteers ON DELETE SET NULL,
    CONSTRAINT end_date_valid CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT verified_valid CHECK (verified_by IS NULL OR verified_at IS NOT NULL)
);
CREATE INDEX idx_project_assignments_project_engagement_id ON project_assignments (project_engagement_id);
CREATE INDEX idx_project_assignments_project_role_id ON project_assignments (project_role_id);
CREATE INDEX idx_project_assignments_verified_by ON project_assignments (verified_by);
CREATE INDEX idx_project_assignments_volunteer_id ON project_assignments (volunteer_id);
CREATE UNIQUE INDEX one_open_assignment_per_role ON project_assignments (volunteer_id, project_engagement_id, project_role_id)
    WHERE end_date IS NULL;

CREATE TRIGGER trg_addresses_updated_at BEFORE UPDATE ON addresses FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_academic_institutions_updated_at BEFORE UPDATE ON academic_institutions FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_volunteers_updated_at BEFORE UPDATE ON volunteers FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_volunteer_emails_updated_at BEFORE UPDATE ON volunteer_emails FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_volunteer_accounts_updated_at BEFORE UPDATE ON volunteer_accounts FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_academic_profiles_updated_at BEFORE UPDATE ON academic_profiles FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_professional_profiles_updated_at BEFORE UPDATE ON professional_profiles FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_chapters_updated_at BEFORE UPDATE ON chapters FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_volunteer_memberships_updated_at BEFORE UPDATE ON volunteer_memberships FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_leadership_areas_updated_at BEFORE UPDATE ON leadership_areas FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_leadership_roles_updated_at BEFORE UPDATE ON leadership_roles FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_leadership_assignments_updated_at BEFORE UPDATE ON leadership_assignments FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_partners_updated_at BEFORE UPDATE ON partners FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_partner_contacts_updated_at BEFORE UPDATE ON partner_contacts FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_projects_updated_at BEFORE UPDATE ON projects FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_project_artifacts_updated_at BEFORE UPDATE ON project_artifacts FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_project_engagements_updated_at BEFORE UPDATE ON project_engagements FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_project_assignments_updated_at BEFORE UPDATE ON project_assignments FOR EACH ROW EXECUTE FUNCTION set_updated_at();
