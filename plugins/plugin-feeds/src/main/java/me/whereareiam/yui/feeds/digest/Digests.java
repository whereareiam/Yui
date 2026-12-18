package me.whereareiam.yui.feeds.digest;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.Deadlines;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.entity.DigestEntryEntity;
import me.whereareiam.yui.feeds.repository.DigestEntryRepository;
import me.whereareiam.yui.feeds.route.Route;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Gathers the stars, forks and watches of a route with a digest in Feeds' table, and sets the deadline its digest is
 * posted at, a {@code digest} after the first one it gathered. Both outlive a restart.
 */
@Component
@RequiredArgsConstructor
public class Digests {
	private final @NotNull DigestEntryRepository entries;
	private final @NotNull Deadlines deadlines;
	private final @NotNull Clock clock;

	/**
	 * @param route a route with a digest
	 * @param event a star, fork or watch it takes
	 */
	public void gather(@NotNull Route route, @NotNull FeedEvent event) {
		Instant now = clock.instant();
		entries.save(new DigestEntryEntity(UUID.randomUUID().toString(), route.getName(), event.getKind(),
				event.getProject().getName(), event.getProject().getUrl(), event.senderName(), now));

		String key = key(route.getName());
		if (deadlines.find(key).isPresent()) return;

		long seconds = Objects.requireNonNull(route.getSettings().getDigest()).getSeconds();
		deadlines.set(new Deadline(key, DigestPosting.ID, route.getName(), now.plusSeconds(seconds)));
	}

	/**
	 * @param route a route's name
	 * @return the key of the deadline its digest is posted at
	 */
	static @NotNull String key(@NotNull String route) {
		return "digest." + route;
	}
}
