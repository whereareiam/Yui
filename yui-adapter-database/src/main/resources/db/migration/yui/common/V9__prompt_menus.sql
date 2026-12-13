-- A prompt's answer is a button or a menu of options, and what was chosen, a button's value or a menu's option,
-- reaches the answer's action with its deadline. The answers kept until now are buttons without a value.

ALTER TABLE yui_deadlines ADD answer VARCHAR(100);

ALTER TABLE yui_prompt_answers ADD kind VARCHAR(8) DEFAULT 'BUTTON' NOT NULL;

ALTER TABLE yui_prompt_answers ADD answer_value VARCHAR(100);

CREATE TABLE yui_prompt_answer_options (
	prompt_key VARCHAR(64) NOT NULL,
	answer_place INTEGER NOT NULL,
	place INTEGER NOT NULL,
	label VARCHAR(100) NOT NULL,
	option_value VARCHAR(100) NOT NULL,
	CONSTRAINT pk_yui_prompt_answer_options PRIMARY KEY (prompt_key, answer_place, place),
	CONSTRAINT fk_yui_prompt_answer_options_prompt FOREIGN KEY (prompt_key) REFERENCES yui_prompts (prompt_key) ON DELETE CASCADE
);
