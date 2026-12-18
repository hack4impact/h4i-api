CREATE TABLE join_requests (
    id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at     timestamptz NOT NULL DEFAULT now(),
    updated_at     timestamptz NOT NULL DEFAULT now(),
    chapter_id     uuid NOT NULL REFERENCES chapters ON DELETE RESTRICT,
    first_name     text NOT NULL,
    last_name      text NOT NULL,
    personal_email text NOT NULL,
    status         text NOT NULL,
    org_email      text,
    decided_by     text,
    decided_at     timestamptz,
    CONSTRAINT status_valid CHECK (status IN ('pending', 'approved', 'rejected', 'completed')),
    CONSTRAINT first_name_valid CHECK (btrim(first_name) <> ''),
    CONSTRAINT last_name_valid CHECK (btrim(last_name) <> ''),
    CONSTRAINT personal_email_valid CHECK (btrim(personal_email) <> ''),
    CONSTRAINT org_email_valid CHECK (status IN ('pending', 'rejected') OR org_email IS NOT NULL),
    CONSTRAINT decided_valid CHECK (status = 'pending' OR decided_at IS NOT NULL)
);
CREATE INDEX idx_join_requests_chapter_id ON join_requests (chapter_id);
CREATE UNIQUE INDEX one_pending_request_per_email ON join_requests (lower(personal_email)) WHERE status = 'pending';
CREATE UNIQUE INDEX unique_requested_org_emails ON join_requests (lower(org_email));
CREATE TRIGGER trg_join_requests_updated_at BEFORE UPDATE ON join_requests FOR EACH ROW EXECUTE FUNCTION set_updated_at();
