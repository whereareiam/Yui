-- The stars, forks and watches a route with a digest gathered, until its digest is posted.
CREATE TABLE feeds_digest_entries (
	id VARCHAR(36) NOT NULL,
	route VARCHAR(64) NOT NULL,
	kind VARCHAR(32) NOT NULL,
	project_name VARCHAR(255) NOT NULL,
	project_url VARCHAR(1024) NOT NULL,
	sender VARCHAR(255),
	received_at ${timestamp} NOT NULL,
	CONSTRAINT pk_feeds_digest_entries PRIMARY KEY (id)
);

CREATE INDEX ix_feeds_digest_entries_route ON feeds_digest_entries (route, received_at);
