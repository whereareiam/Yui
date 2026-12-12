-- Every ticket: its thread, topic and description, who claimed it, and when and why it closed, if it did. A closed
-- ticket's thread stays archived, so it can be opened again with the same openers.
CREATE TABLE tickets_tickets (
	id BIGINT ${identity},
	channel_id BIGINT NOT NULL,
	topic VARCHAR(64) NOT NULL,
	description VARCHAR(4000) NOT NULL,
	claimer_id BIGINT,
	opened_at ${timestamp} NOT NULL,
	closed_at ${timestamp},
	close_reason VARCHAR(1024),
	CONSTRAINT pk_tickets_tickets PRIMARY KEY (id),
	CONSTRAINT uq_tickets_tickets_channel UNIQUE (channel_id)
);

CREATE TABLE tickets_openers (
	ticket_id BIGINT NOT NULL,
	user_id BIGINT NOT NULL,
	CONSTRAINT pk_tickets_openers PRIMARY KEY (ticket_id, user_id),
	CONSTRAINT fk_tickets_openers_ticket FOREIGN KEY (ticket_id) REFERENCES tickets_tickets (id) ON DELETE CASCADE
);
