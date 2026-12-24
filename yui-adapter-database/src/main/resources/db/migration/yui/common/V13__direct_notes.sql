-- Yui keeps which server sent a single message with buttons into a direct message, so that their use reaches that server
-- alone, whichever server the direct message belongs to.

CREATE TABLE yui_direct_notes (
	message_id BIGINT NOT NULL,
	server_id BIGINT NOT NULL,
	sent_at ${timestamp} NOT NULL,
	CONSTRAINT pk_yui_direct_notes PRIMARY KEY (message_id)
);

CREATE INDEX ix_yui_direct_notes_sent_at ON yui_direct_notes (sent_at);
