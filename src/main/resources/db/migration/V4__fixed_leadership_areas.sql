DROP TABLE leadership_role_areas;
DROP TABLE leadership_areas;

CREATE TABLE leadership_role_areas (
    leadership_role_id uuid NOT NULL REFERENCES leadership_roles ON DELETE CASCADE,
    area               text NOT NULL,
    PRIMARY KEY (leadership_role_id, area),
    CONSTRAINT area_valid CHECK (area IN ('chapter', 'volunteers', 'projects', 'partners', 'mentors', 'finance'))
);
