package me.whereareiam.yui.common.deadline;

import lombok.Getter;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.DeadlineAction;
import me.whereareiam.yui.api.deadline.prompt.AnswererCheck;
import me.whereareiam.yui.api.persistence.core.deadline.DeadlinePersistence;
import me.whereareiam.yui.api.persistence.core.deadline.PromptPersistence;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.threeten.extra.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Yui's deadlines and prompts put together without threads, Discord or a database: a clock the test moves, a
 * scheduler that runs what is due when asked, Discord as notes, the database as maps that outlive a restart of the
 * testbed, an action that notes what it ran, and the answerer check {@code guests} of the members in {@link #guests}.
 */
@Getter
final class DeadlineTestbed {
	static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");

	private final MutableClock clock;
	private final ManualScheduler scheduler;
	private final KeptDeadlines keptDeadlines;
	private final KeptPrompts keptPrompts;
	private final List<Deadline> ran = new ArrayList<>();
	private final Set<Long> guests = new HashSet<>();
	private final DefaultDeadlines deadlines;
	private final RecordingPromptPosts posts = new RecordingPromptPosts();
	private final DefaultPrompts prompts;

	DeadlineTestbed() {
		this(MutableClock.of(NOON, ZoneOffset.UTC), new KeptDeadlines(), new KeptPrompts());
	}

	private DeadlineTestbed(MutableClock clock, KeptDeadlines keptDeadlines, KeptPrompts keptPrompts) {
		this.clock = clock;
		this.scheduler = new ManualScheduler(clock);
		this.keptDeadlines = keptDeadlines;
		this.keptPrompts = keptPrompts;

		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		beans.addBean("deadlines", keptDeadlines);
		beans.addBean("prompts", keptPrompts);
		deadlines = new DefaultDeadlines(beans.getBeanProvider(DeadlinePersistence.class), beans.getBeanProvider(DeadlineAction.class),
				scheduler);
		PromptAnswerers answerers = new PromptAnswerers(beans.getBeanProvider(AnswererCheck.class));
		prompts = new DefaultPrompts(beans.getBeanProvider(PromptPersistence.class), deadlines, posts, answerers, clock);
		beans.addBean("guests", AnswererCheck.of("guests", (prompt, member) -> guests.contains(member)));
		beans.addBean("prompt", prompts);
		beans.addBean("noted", DeadlineAction.of("noted", ran::add));
		beans.addBean("answered", DeadlineAction.of("answered", ran::add));
		deadlines.load();
		prompts.load();
	}

	/**
	 * @return the testbed as it is after a restart: the same database and clock, nothing of memory, not started
	 */
	DeadlineTestbed restarted() {
		return new DeadlineTestbed(clock, keptDeadlines, keptPrompts);
	}

	/**
	 * Moves the clock and runs what came due.
	 */
	void pass(Duration time) {
		clock.add(time);
		scheduler.runDue();
	}

	/**
	 * {@code yui_deadlines} as a map.
	 */
	static final class KeptDeadlines implements DeadlinePersistence {
		private final Map<String, Deadline> rows = new LinkedHashMap<>();

		@Override
		public void save(Deadline deadline) {
			rows.put(deadline.getKey(), deadline);
		}

		@Override
		public void remove(String key) {
			rows.remove(key);
		}

		@Override
		public List<Deadline> all() {
			return List.copyOf(rows.values());
		}
	}

	/**
	 * {@code yui_prompts} as a map.
	 */
	static final class KeptPrompts implements PromptPersistence {
		private final Map<String, Stored> rows = new LinkedHashMap<>();

		@Override
		public void save(Stored prompt) {
			rows.put(prompt.getPrompt().getKey(), prompt);
		}

		@Override
		public void remove(String key) {
			rows.remove(key);
		}

		@Override
		public List<Stored> all() {
			return List.copyOf(rows.values());
		}
	}
}
