-- Topics became items of groups, and a picked item of a group no longer shown to the member is kept, not shown.
-- Nothing of the topics is carried over: members pick again.
CREATE TABLE interests_item_picks (
	user_id BIGINT NOT NULL,
	item VARCHAR(64) NOT NULL,
	shown BOOLEAN NOT NULL,
	CONSTRAINT pk_interests_item_picks PRIMARY KEY (user_id, item)
);

DROP TABLE interests_picks;
