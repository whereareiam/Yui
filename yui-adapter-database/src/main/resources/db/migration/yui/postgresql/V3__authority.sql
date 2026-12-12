-- Yui keeps which Discord channel each key of channels.yml is, so it deletes only channels it made, and which members'
-- permission overwrites it wrote, so it takes back only its own.

CREATE TABLE yui_authority_channels (
	declared_key VARCHAR(128) NOT NULL,
	channel_id BIGINT NOT NULL,
	CONSTRAINT pk_yui_authority_channels PRIMARY KEY (declared_key)
);

CREATE TABLE yui_authority_overwrites (
	channel_id BIGINT NOT NULL,
	member_id BIGINT NOT NULL,
	CONSTRAINT pk_yui_authority_overwrites PRIMARY KEY (channel_id, member_id)
);

CREATE INDEX ix_yui_authority_overwrites_member ON yui_authority_overwrites (member_id);
