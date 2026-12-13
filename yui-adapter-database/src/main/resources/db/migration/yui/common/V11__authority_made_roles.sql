-- Yui keeps which Discord role each key of roles/ is, so it keeps and deletes only roles it made or took over.

CREATE TABLE yui_authority_roles (
	declared_key VARCHAR(128) NOT NULL,
	role_id BIGINT NOT NULL,
	CONSTRAINT pk_yui_authority_roles PRIMARY KEY (declared_key)
);
