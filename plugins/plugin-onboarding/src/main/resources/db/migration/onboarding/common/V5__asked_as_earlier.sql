-- Whether a member's onboarding began as one of an earlier member, marked on their welcome step's row, so that finishing
-- it is told apart from a first verification.
ALTER TABLE onboarding_asked_steps ADD COLUMN earlier BOOLEAN DEFAULT FALSE NOT NULL;
