-- Since when a member has their points, from which a grudge fades, and when the agent last accepted an apology of theirs.
-- Points kept until now count from the day of this change.
ALTER TABLE assistant_standing ADD COLUMN points_since ${timestamp} DEFAULT CURRENT_TIMESTAMP NOT NULL;
ALTER TABLE assistant_standing ADD COLUMN forgiven_at ${timestamp};
