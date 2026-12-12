-- The message each kept post stands in, and a digest of what it shows, so an unchanged post is not edited again.
CREATE TABLE posts_messages (
	post_id VARCHAR(128) NOT NULL,
	channel_id BIGINT NOT NULL,
	message_id BIGINT NOT NULL,
	digest VARCHAR(64) NOT NULL,
	CONSTRAINT pk_posts_messages PRIMARY KEY (post_id)
);

CREATE INDEX ix_posts_messages_message ON posts_messages (message_id);
