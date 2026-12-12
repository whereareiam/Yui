-- The steps of onboarding each member was asked, entering the welcome step being asked to onboard at all, so a step is
-- asked of an earlier member once; running marks the steps a running onboarding asks again, kept over a restart.
CREATE TABLE onboarding_asked_steps (
	user_id BIGINT NOT NULL,
	step VARCHAR(64) NOT NULL,
	asked_at ${timestamp} NOT NULL,
	running BOOLEAN NOT NULL,
	CONSTRAINT pk_onboarding_asked_steps PRIMARY KEY (user_id, step)
);

-- Whom onboarding was started for is now the welcome step's row above.
DROP TABLE onboarding_asked;
