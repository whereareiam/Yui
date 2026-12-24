-- The logins that wait for a member's answer in a direct message, by the network's own id for each. A row goes once the
-- question is answered, closed or expired; its id is what the message's buttons carry.
CREATE TABLE identica_questions (
	id VARCHAR(36) NOT NULL,
	network VARCHAR(32) NOT NULL,
	instance_name VARCHAR(64) NOT NULL,
	question VARCHAR(128) NOT NULL,
	user_id BIGINT NOT NULL,
	account_id VARCHAR(64) NOT NULL,
	account_name VARCHAR(64) NOT NULL,
	expires_at ${timestamp} NOT NULL,
	message_id BIGINT,
	CONSTRAINT pk_identica_questions PRIMARY KEY (id),
	CONSTRAINT uq_identica_questions_question UNIQUE (network, question)
);

-- What each network last called itself, by its id in settings.yml, to name one that is offline.
CREATE TABLE identica_networks (
	network VARCHAR(32) NOT NULL,
	name VARCHAR(64) NOT NULL,
	CONSTRAINT pk_identica_networks PRIMARY KEY (network)
);
