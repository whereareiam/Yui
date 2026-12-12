-- Written once for every database: the placeholders spell the identity column and the timestamp of each.
CREATE TABLE greeting_words (
	id BIGINT ${identity},
	word VARCHAR(64) NOT NULL,
	added_at ${timestamp} NOT NULL,
	CONSTRAINT pk_greeting_words PRIMARY KEY (id)
);
