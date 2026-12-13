-- Rooms that are open: their voice channel, setup and whether they are locked. Owner and invited members are the people
-- of the room's conversation, which Yui keeps.
CREATE TABLE rooms_rooms (
	channel_id BIGINT NOT NULL,
	locked BOOLEAN NOT NULL,
	room_name VARCHAR(80),
	user_limit INTEGER NOT NULL,
	admission VARCHAR(16) NOT NULL,
	roles VARCHAR(1000) NOT NULL,
	languages VARCHAR(500) NOT NULL,
	visible BOOLEAN NOT NULL,
	departure VARCHAR(16) NOT NULL,
	heir_id BIGINT NOT NULL,
	CONSTRAINT pk_rooms_rooms PRIMARY KEY (channel_id)
);

-- The members a room's owner kicked, kept out for as long as the room lives.
CREATE TABLE rooms_barred (
	channel_id BIGINT NOT NULL,
	user_id BIGINT NOT NULL,
	CONSTRAINT pk_rooms_barred PRIMARY KEY (channel_id, user_id)
);

-- Each member's last setup, which their next room starts from.
CREATE TABLE rooms_last_setups (
	user_id BIGINT NOT NULL,
	room_name VARCHAR(80),
	user_limit INTEGER NOT NULL,
	admission VARCHAR(16) NOT NULL,
	roles VARCHAR(1000) NOT NULL,
	languages VARCHAR(500) NOT NULL,
	visible BOOLEAN NOT NULL,
	departure VARCHAR(16) NOT NULL,
	heir_id BIGINT NOT NULL,
	CONSTRAINT pk_rooms_last_setups PRIMARY KEY (user_id)
);

-- The setups members saved by name.
CREATE TABLE rooms_presets (
	user_id BIGINT NOT NULL,
	preset VARCHAR(64) NOT NULL,
	room_name VARCHAR(80),
	user_limit INTEGER NOT NULL,
	admission VARCHAR(16) NOT NULL,
	roles VARCHAR(1000) NOT NULL,
	languages VARCHAR(500) NOT NULL,
	visible BOOLEAN NOT NULL,
	departure VARCHAR(16) NOT NULL,
	heir_id BIGINT NOT NULL,
	CONSTRAINT pk_rooms_presets PRIMARY KEY (user_id, preset)
);
