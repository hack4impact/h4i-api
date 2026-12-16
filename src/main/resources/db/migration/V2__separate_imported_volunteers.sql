ALTER TABLE volunteer_emails
    DROP CONSTRAINT volunteer_emails_email_key,
    ADD UNIQUE (email, source);

ALTER TABLE volunteer_accounts
    DROP CONSTRAINT volunteer_accounts_provider_external_id_key,
    ADD UNIQUE (provider, external_id, source);
