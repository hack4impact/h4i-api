ALTER TABLE academic_institutions DROP CONSTRAINT unique_academic_institutions;
ALTER TABLE leadership_areas DROP CONSTRAINT unique_areas;
ALTER TABLE project_roles DROP CONSTRAINT unique_names;
DROP INDEX unique_chapter_names;
DROP INDEX unique_partner_names;
DROP INDEX unique_project_names;

CREATE UNIQUE INDEX unique_academic_institutions ON academic_institutions (lower(name));
CREATE UNIQUE INDEX unique_areas ON leadership_areas (lower(name));
CREATE UNIQUE INDEX unique_leadership_roles ON leadership_roles (lower(name));
CREATE UNIQUE INDEX unique_project_roles ON project_roles (lower(name));
CREATE UNIQUE INDEX unique_chapter_names ON chapters (lower(name)) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX unique_partner_names ON partners (lower(name)) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX unique_project_names ON projects (lower(name)) WHERE deleted_at IS NULL;

ALTER TABLE addresses
    ADD CONSTRAINT postal_code_valid CHECK (btrim(postal_code) <> '');
ALTER TABLE academic_institutions
    ADD CONSTRAINT name_valid CHECK (btrim(name) <> '');
ALTER TABLE volunteers
    ADD CONSTRAINT first_name_valid CHECK (btrim(first_name) <> ''),
    ADD CONSTRAINT last_name_valid CHECK (btrim(last_name) <> '');
ALTER TABLE volunteer_emails
    ADD CONSTRAINT email_valid CHECK (btrim(email) <> '');
ALTER TABLE volunteer_accounts
    ADD CONSTRAINT external_id_valid CHECK (btrim(external_id) <> '');
ALTER TABLE academic_profiles
    ADD CONSTRAINT major_valid CHECK (btrim(major) <> ''),
    ADD CONSTRAINT degree_type_valid CHECK (btrim(degree_type) <> '');
ALTER TABLE professional_profiles
    ADD CONSTRAINT employer_valid CHECK (btrim(employer) <> ''),
    ADD CONSTRAINT job_title_valid CHECK (btrim(job_title) <> '');
ALTER TABLE chapters
    ADD CONSTRAINT name_valid CHECK (btrim(name) <> ''),
    ADD CONSTRAINT code_valid CHECK (btrim(code) <> '');
ALTER TABLE leadership_areas
    ADD CONSTRAINT name_valid CHECK (btrim(name) <> '');
ALTER TABLE leadership_roles
    ADD CONSTRAINT name_valid CHECK (btrim(name) <> '');
ALTER TABLE partners
    ADD CONSTRAINT name_valid CHECK (btrim(name) <> '');
ALTER TABLE partner_contacts
    ADD CONSTRAINT first_name_valid CHECK (btrim(first_name) <> ''),
    ADD CONSTRAINT last_name_valid CHECK (btrim(last_name) <> ''),
    ADD CONSTRAINT title_valid CHECK (btrim(title) <> '');
ALTER TABLE projects
    ADD CONSTRAINT name_valid CHECK (btrim(name) <> '');
ALTER TABLE project_roles
    ADD CONSTRAINT name_valid CHECK (btrim(name) <> '');
