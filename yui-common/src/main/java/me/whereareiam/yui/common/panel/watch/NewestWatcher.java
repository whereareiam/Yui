package me.whereareiam.yui.common.panel.watch;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.type.panel.PanelKind;
import me.whereareiam.yui.common.panel.DefaultPanelService;
import me.whereareiam.yui.common.panel.KeptPanel;
import me.whereareiam.yui.common.panel.PanelPublisher;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the panels placed as {@link PanelKind#NEWEST} at the bottom of their channels: counts what people write after
 * them and, once enough was written and the channel went quiet, moves them down, checking on Yui's scheduler. Bots'
 * messages, and those of other servers, do not count.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class NewestWatcher extends ListenerAdapter {
	private static final Duration CHECK = Duration.ofSeconds(15);

	private final Map<Long, Activity> activity = new ConcurrentHashMap<>();
	private final @NotNull DefaultPanelService panels;
	private final @NotNull PanelPublisher publisher;
	private final @NotNull Clock clock;
	private final @NotNull Scheduler scheduler;
	private final @NotNull HomeGuild home;
	private @Nullable ScheduledJob checks;

	@PostConstruct
	void start() {
		checks = scheduler.every("move the newest panels down", CHECK, this::check);
	}

	@PreDestroy
	void stop() {
		ScheduledJob scheduled = checks;
		if (scheduled != null) scheduled.cancel();
	}

	@Override
	public void onMessageReceived(@NotNull MessageReceivedEvent event) {
		if (event.getAuthor().isBot() || !event.isFromGuild() || !home.is(event.getGuild())) return;

		long channel = event.getChannel().getIdLong();
		boolean watched = panels.panels().stream().anyMatch(panel -> panel.getChannel() == channel && newest(panel));
		if (watched) activity.computeIfAbsent(channel, ignored -> new Activity()).written(clock.instant());
	}

	private void check() {
		Instant now = clock.instant();
		panels.kept().stream()
				.filter(kept -> newest(kept.getPanel()))
				.filter(kept -> due(kept.getPanel(), now))
				.toList()
				.forEach(this::move);
	}

	private static boolean newest(Panel panel) {
		return panel.getPlacement().getKind() == PanelKind.NEWEST;
	}

	private boolean due(Panel panel, Instant now) {
		Activity channel = activity.get(panel.getChannel());
		if (channel == null) return false;

		Panel.Placement placement = panel.getPlacement();
		Instant quietSince = channel.getLast().plusSeconds(placement.getQuiet().getSeconds());

		return channel.getCount() >= placement.getAfter() && !now.isBefore(quietSince);
	}

	private void move(KeptPanel kept) {
		Panel panel = kept.getPanel();
		Activity moved = activity.remove(panel.getChannel());
		log.info("[Panels] Moving {} to the bottom after {} messages", panel.getId(), moved == null ? 0 : moved.getCount());
		publisher.move(kept);
	}

	/**
	 * What people wrote in a channel since its newest panels last moved.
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
