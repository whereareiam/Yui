-- A limit's subject is a member or a shared subject, such as an agent's budget for everyone, so a window is kept by
-- the type and key of its subject; and a window counts amounts, such as tokens, not only uses. The windows kept until
-- now are members' and stay as they were.

CREATE TABLE yui_limits_kept (
	bucket VARCHAR(128) NOT NULL,
	subject_id BIGINT NOT NULL,
	ends_at ${timestamp} NOT NULL,
	uses INT NOT NULL
);

INSERT INTO yui_limits_kept (bucket, subject_id, ends_at, uses)
SELECT bucket, subject_id, ends_at, uses FROM yui_limits;

DROP TABLE yui_limits;

CREATE TABLE yui_limits (
	bucket VARCHAR(128) NOT NULL,
	subject_type VARCHAR(16) NOT NULL,
	subject_key VARCHAR(128) NOT NULL,
	ends_at ${timestamp} NOT NULL,
	taken BIGINT NOT NULL,
	CONSTRAINT pk_yui_limits PRIMARY KEY (bucket, subject_type, subject_key)
);

CREATE INDEX ix_yui_limits_ends_at ON yui_limits (ends_at);

INSERT INTO yui_limits (bucket, subject_type, subject_key, ends_at, taken)
SELECT bucket, 'MEMBER', CONCAT(subject_id, ''), ends_at, uses FROM yui_limits_kept;

DROP TABLE yui_limits_kept;
