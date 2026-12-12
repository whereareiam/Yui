-- Yui keeps the windows of the cooldowns and quotas that must outlive a restart: per bucket and subject, when the
-- window ends and how many uses it counted.

CREATE TABLE yui_limits (
	bucket VARCHAR(128) NOT NULL,
	subject_id BIGINT NOT NULL,
	ends_at ${timestamp} NOT NULL,
	uses INT NOT NULL,
	CONSTRAINT pk_yui_limits PRIMARY KEY (bucket, subject_id)
);

CREATE INDEX ix_yui_limits_ends_at ON yui_limits (ends_at);
