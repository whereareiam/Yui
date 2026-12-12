-- Members onboarding was started for, once each: earlier-members: ask-once asks nobody twice.
CREATE TABLE onboarding_asked (
	user_id BIGINT NOT NULL,
	asked_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
	CONSTRAINT pk_onboarding_asked PRIMARY KEY (user_id)
);

-- How many reminders a member got since their last answer, so a restart sends none twice.
CREATE TABLE onboarding_reminders (
	user_id BIGINT NOT NULL,
	answered_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
	sent INTEGER NOT NULL,
	CONSTRAINT pk_onboarding_reminders PRIMARY KEY (user_id)
);
