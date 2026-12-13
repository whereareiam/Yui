-- Where roles stand for a channel's entry, Yui writes the roles' overwrites instead of one per member, and keeps which
-- roles' overwrites it wrote, so it takes back only its own.

CREATE TABLE yui_authority_role_overwrites (
	channel_id BIGINT NOT NULL,
	role_id BIGINT NOT NULL,
	CONSTRAINT pk_yui_authority_role_overwrites PRIMARY KEY (channel_id, role_id)
);
