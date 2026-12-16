ALTER TABLE volunteer_emails
    DROP CONSTRAINT unique_emails,
    ADD CONSTRAINT unique_emails UNIQUE (email, source);

ALTER TABLE volunteer_accounts
    DROP CONSTRAINT unique_accounts,
    ADD CONSTRAINT unique_accounts UNIQUE (provider, external_id, source);
