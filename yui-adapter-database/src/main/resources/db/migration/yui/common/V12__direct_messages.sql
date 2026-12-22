-- Yui keeps which server a direct message belongs to, the one that last opened a conversation in it, so that what is
-- written there reaches that server alone.

CREATE TABLE yui_direct_messages (
	channel_id BIGINT NOT NULL,
	server_id BIGINT NOT NULL,
	CONSTRAINT pk_yui_direct_messages PRIMARY KEY (channel_id)
);
