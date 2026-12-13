-- The versions of each polled project seen before, so that each is posted once.
CREATE TABLE feeds_modrinth_versions (
	id VARCHAR(160) NOT NULL,
	project VARCHAR(64) NOT NULL,
	version_id VARCHAR(64) NOT NULL,
	CONSTRAINT pk_feeds_modrinth_versions PRIMARY KEY (id)
);

CREATE INDEX ix_feeds_modrinth_versions_project ON feeds_modrinth_versions (project);
