-- Yui keeps where each running journey stands and which conversations it has open, so both outlive a restart.
-- Each database has its own copy of this file, because they spell a timestamp differently.

CREATE TABLE yui_journey_positions (
	journey_id VARCHAR(64) NOT NULL,
	participant_id BIGINT NOT NULL,
	step_id VARCHAR(64) NOT NULL,
	started_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
	answered_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
	CONSTRAINT pk_yui_journey_positions PRIMARY KEY (journey_id, participant_id)
);

CREATE TABLE yui_conversations (
	channel_id BIGINT NOT NULL,
	purpose VARCHAR(64) NOT NULL,
	type VARCHAR(16) NOT NULL,
	opened_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
	CONSTRAINT pk_yui_conversations PRIMARY KEY (channel_id)
);

CREATE TABLE yui_conversation_members (
	channel_id BIGINT NOT NULL,
	member_id BIGINT NOT NULL,
	CONSTRAINT pk_yui_conversation_members PRIMARY KEY (channel_id, member_id),
	CONSTRAINT fk_yui_conversation_members_conversation FOREIGN KEY (channel_id) REFERENCES yui_conversations (channel_id) ON DELETE CASCADE
);
