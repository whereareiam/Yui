package me.whereareiam.yui.posts.post;

import jakarta.annotation.PreDestroy;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.posts.api.model.Post;
import me.whereareiam.yui.posts.api.type.PostKind;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Keeps the posts of kind {@link PostKind#NEWEST} at the bottom of their channels: counts what people write after
 * them and, once enough was written and the channel went quiet, moves them down. Bots' messages do not count.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NewestWatcher extends ListenerAdapter {
	private static final long CHECK_SECONDS = 15;

	private final Map<Long, Activity> activity = new ConcurrentHashMap<>();
	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "yui-posts-newest");
		thread.setDaemon(true);

		return thread;
	});

	private final @NotNull DefaultPostService posts;
	private final @NotNull PostPublisher publisher;
	private final @NotNull Clock clock;

	public void start() {
		scheduler.scheduleWithFixedDelay(this::check, CHECK_SECONDS, CHECK_SECONDS, TimeUnit.SECONDS);
	}

	@PreDestroy
	void stop() {
		scheduler.shutdownNow();
	}

	@Override
	public void onMessageReceived(@NotNull MessageReceivedEvent event) {
		if (event.getAuthor().isBot() || !event.isFromGuild()) return;

		long channel = event.getChannel().getIdLong();
		boolean watched = posts.posts().stream().anyMatch(post -> post.getKind() == PostKind.NEWEST && post.getChannel() == channel);
		if (watched) activity.computeIfAbsent(channel, ignored -> new Activity()).written(clock.instant());
	}

	private void check() {
		Instant now = clock.instant();
		posts.kept().stream()
				.filter(kept -> kept.getPost().getKind() == PostKind.NEWEST)
				.filter(kept -> due(kept.getPost(), now))
				.toList()
				.forEach(this::move);
	}

	private boolean due(Post post, Instant now) {
		Activity channel = activity.get(post.getChannel());
		if (channel == null) return false;

		Post.Newest newest = post.getNewest();
		Instant quietSince = channel.getLast().plusSeconds(newest.getQuiet().getSeconds());

		return channel.getCount() >= newest.getAfter() && !now.isBefore(quietSince);
	}

	private void move(KeptPost kept) {
		Post post = kept.getPost();
		Activity moved = activity.remove(post.getChannel());
		log.info("[Posts] Moving {} to the bottom after {} messages", post.getId(), moved == null ? 0 : moved.getCount());
		publisher.move(kept);
	}

	/**
	 * What people wrote in a channel since its newest posts last moved.
	 */
	@Getter
	private static final class Activity {
		private int count;
		private @NotNull Instant last = Instant.EPOCH;

		synchronized void written(@NotNull Instant at) {
			count++;
			last = at;
		}
	}
}
