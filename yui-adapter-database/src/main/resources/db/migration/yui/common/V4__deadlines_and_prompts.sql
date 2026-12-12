-- Yui keeps its deadlines, and the prompts it asks on them with how far each got, so that both outlive a restart.

CREATE TABLE yui_deadlines (
	deadline_key VARCHAR(128) NOT NULL,
	action VARCHAR(128) NOT NULL,
	subject VARCHAR(128) NOT NULL,
	due_at ${timestamp} NOT NULL,
	CONSTRAINT pk_yui_deadlines PRIMARY KEY (deadline_key)
);

CREATE TABLE yui_prompts (
	prompt_key VARCHAR(64) NOT NULL,
	channel_id BIGINT NOT NULL,
	subject VARCHAR(128) NOT NULL,
	due_at ${timestamp} NOT NULL,
	default_action VARCHAR(128),
	question_title VARCHAR(256),
	question_description VARCHAR(4000),
	question_asks_at ${timestamp},
	asked BOOLEAN NOT NULL,
	message_id BIGINT,
	reminded INTEGER NOT NULL,
	CONSTRAINT pk_yui_prompts PRIMARY KEY (prompt_key)
);

CREATE TABLE yui_prompt_answers (
	prompt_key VARCHAR(64) NOT NULL,
	place INTEGER NOT NULL,
	label VARCHAR(80) NOT NULL,
	action VARCHAR(128) NOT NULL,
	CONSTRAINT pk_yui_prompt_answers PRIMARY KEY (prompt_key, place),
	CONSTRAINT fk_yui_prompt_answers_prompt FOREIGN KEY (prompt_key) REFERENCES yui_prompts (prompt_key) ON DELETE CASCADE
);

CREATE TABLE yui_prompt_reminders (
	prompt_key VARCHAR(64) NOT NULL,
	place INTEGER NOT NULL,
	remind_at ${timestamp} NOT NULL,
	title VARCHAR(256) NOT NULL,
	description VARCHAR(4000) NOT NULL,
	CONSTRAINT pk_yui_prompt_reminders PRIMARY KEY (prompt_key, place),
	CONSTRAINT fk_yui_prompt_reminders_prompt FOREIGN KEY (prompt_key) REFERENCES yui_prompts (prompt_key) ON DELETE CASCADE
);
