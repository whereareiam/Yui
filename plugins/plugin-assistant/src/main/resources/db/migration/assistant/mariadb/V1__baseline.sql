-- How each agent regards each member: their points, under "<agent>:<member>".
CREATE TABLE assistant_standing (
	id VARCHAR(96) NOT NULL,
	points INT NOT NULL,
	CONSTRAINT pk_assistant_standing PRIMARY KEY (id)
);

-- Members' own histories with agents of scope member, whose history no channel holds.
CREATE TABLE assistant_turns (
	id BIGINT NOT NULL AUTO_INCREMENT,
	agent VARCHAR(64) NOT NULL,
	member_id VARCHAR(32) NOT NULL,
	from_agent BOOLEAN NOT NULL,
	speaker VARCHAR(100) NOT NULL,
	content VARCHAR(4000) NOT NULL,
	written_at TIMESTAMP NOT NULL,
	CONSTRAINT pk_assistant_turns PRIMARY KEY (id)
);

CREATE INDEX ix_assistant_turns_member ON assistant_turns (agent, member_id, id);

-- Short notes each agent keeps about members, which it reads when they talk.
CREATE TABLE assistant_notes (
	id BIGINT NOT NULL AUTO_INCREMENT,
	agent VARCHAR(64) NOT NULL,
	member_id VARCHAR(32) NOT NULL,
	note VARCHAR(200) NOT NULL,
	written_at TIMESTAMP NOT NULL,
	CONSTRAINT pk_assistant_notes PRIMARY KEY (id)
);

CREATE INDEX ix_assistant_notes_member ON assistant_notes (agent, member_id, id);
