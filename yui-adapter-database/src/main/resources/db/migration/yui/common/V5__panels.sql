-- Yui keeps the message each panel stands in, so it edits the message in place after a restart rather than posting it
-- again, and finds the panel again from the message a button or menu is under.

CREATE TABLE yui_panel_messages (
	panel_id VARCHAR(128) NOT NULL,
	channel_id BIGINT NOT NULL,
	message_id BIGINT NOT NULL,
	digest VARCHAR(64),
	CONSTRAINT pk_yui_panel_messages PRIMARY KEY (panel_id)
);

CREATE UNIQUE INDEX ux_yui_panel_messages_message ON yui_panel_messages (message_id);
