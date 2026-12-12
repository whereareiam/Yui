-- A prompt's question names who may answer it, kept with it so it holds after a restart: a fixed set of members, a
-- check found by its id, or anyone. A deadline an answer set off keeps who answered.

ALTER TABLE yui_deadlines ADD answerer BIGINT;

ALTER TABLE yui_prompts ADD answerers VARCHAR(16);

ALTER TABLE yui_prompts ADD answerer_check VARCHAR(128);

CREATE TABLE yui_prompt_answerers (
	prompt_key VARCHAR(64) NOT NULL,
	member_id BIGINT NOT NULL,
	CONSTRAINT pk_yui_prompt_answerers PRIMARY KEY (prompt_key, member_id),
	CONSTRAINT fk_yui_prompt_answerers_prompt FOREIGN KEY (prompt_key) REFERENCES yui_prompts (prompt_key) ON DELETE CASCADE
);

-- The questions asked until now are conversations' warnings: their Keep open is for the people in the conversation.
UPDATE yui_prompts SET answerers = 'CHECK', answerer_check = 'conversation.members' WHERE question_title IS NOT NULL;
