\set ON_ERROR_STOP on

DO $$
BEGIN
	IF current_database() NOT LIKE '%staging%' THEN
		RAISE EXCEPTION 'Refusing to anonymize %, which is not a staging database', current_database();
	END IF;
END
$$;

BEGIN;

UPDATE volunteers SET first_name = 'Volunteer', last_name = left(id::text, 8), preferred_name = NULL, notes = NULL;
UPDATE volunteer_emails SET email = id || '@example.org';
UPDATE volunteer_accounts SET external_id = id::text;
UPDATE professional_profiles SET employer = 'Employer ' || left(id::text, 8), job_title = 'Job title';
UPDATE partner_contacts
	SET first_name = 'Contact',
		last_name = left(id::text, 8),
		email = CASE WHEN email IS NOT NULL THEN id || '@example.org' END,
		phone = CASE WHEN phone IS NOT NULL THEN '555-0100' END;
UPDATE partners SET email = NULL, ein = NULL, notes = NULL;
UPDATE addresses SET name = NULL, line1 = NULL, line2 = NULL;
UPDATE chapters SET notes = NULL;
UPDATE projects SET notes = NULL;

DO $$
BEGIN
	IF to_regclass('join_requests') IS NOT NULL THEN
		DELETE FROM join_requests;
	END IF;
	IF to_regclass('event_publication') IS NOT NULL THEN
		DELETE FROM event_publication;
	END IF;
END
$$;

COMMIT;
