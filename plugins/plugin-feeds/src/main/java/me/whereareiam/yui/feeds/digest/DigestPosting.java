package me.whereareiam.yui.feeds.digest;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.DeadlineAction;
import me.whereareiam.yui.feeds.entity.DigestEntryEntity;
import me.whereareiam.yui.feeds.post.FeedPosts;
import me.whereareiam.yui.feeds.repository.DigestEntryRepository;
import me.whereareiam.yui.feeds.route.Route;
import me.whereareiam.yui.feeds.route.Routes;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Posts a route's digest when its deadline passes and forgets what it gathered. The digest of a route that is gone from
 * {@code settings.yml} is dropped.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DigestPosting implements DeadlineAction {
	/**
	 * The action's id, which Yui qualifies with Feeds' own.
	 */
	static final String ID = "post-digest";

	/**
	 * The most embeds Discord takes in one message.
	 */
	private static final int EMBEDS = 10;

	private final @NotNull DigestEntryRepository entries;
	private final @NotNull Routes routes;
	private final @NotNull DigestView view;
	private final @NotNull FeedPosts posts;

	@Override
	public @NotNull String getId() {
		return ID;
	}

	@Override
	public void run(@NotNull Deadline deadline) {
		String name = deadline.getSubject();
		List<DigestEntryEntity> gathered = entries.findByRouteOrderByReceivedAtAsc(name);
		entries.deleteAll(gathered);

		Optional<Route> route = routes.find(name);
		if (route.isEmpty()) {
			log.info("[Feeds] The route {} is gone, so its digest of {} entries is dropped", name, gathered.size());
			return;
		}

		List<MessageEmbed> embeds = view.render(gathered);
		for (int from = 0; from < embeds.size(); from += EMBEDS)
			posts.send(route.get().getChannel(), embeds.subList(from, Math.min(from + EMBEDS, embeds.size())));
	}
}
