-- The entries of each polled feed seen before, by the SHA-256 of their id, so that each is posted once.
CREATE TABLE feeds_rss_entries (
	id VARCHAR(130) NOT NULL,
	feed VARCHAR(64) NOT NULL,
	entry VARCHAR(64) NOT NULL,
	CONSTRAINT pk_feeds_rss_entries PRIMARY KEY (id)
);

CREATE INDEX ix_feeds_rss_entries_feed ON feeds_rss_entries (feed);
