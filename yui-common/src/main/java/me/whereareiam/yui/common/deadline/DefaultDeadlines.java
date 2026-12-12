package me.whereareiam.yui.common.deadline;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.DeadlineAction;
import me.whereareiam.yui.api.deadline.Deadlines;
import me.whereareiam.yui.api.persistence.core.deadline.DeadlinePersistence;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/**
 * Yui's {@link Deadlines}: kept in memory and, where Yui has a database, in {@code yui_deadlines}, each timed on Yui's
 * {@link Scheduler}. They start running once Yui has started, after the journeys and conversations of before a
 * restart were taken up, so a deadline that passed while Yui was away finds what it is about. A deadline whose action
 * is not there, its plugin stopped, waits until the action is registered again.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultDeadlines implements Deadlines, LifecycleTask {
	/**
	 * What the id of an action or an answerer check is: its own, qualified with its plugin's for a plugin's.
	 */
	static final Pattern ID = Pattern.compile("[a-z0-9.-]+(:[a-z0-9.-]+)?");

	private final @NotNull ObjectProvider<DeadlinePersistence> persistence;
	private final @NotNull ObjectProvider<DeadlineAction> yuiActions;
	private final @NotNull Scheduler scheduler;
	private final Map<String, Deadline> deadlines = new HashMap<>();
	private final Map<String, ScheduledJob> timers = new HashMap<>();
	private final Map<String, DeadlineAction> actions = new HashMap<>();
	private boolean running;

	/**
	 * Reads the deadlines kept in the database, as Yui starts.
	 */
	@PostConstruct
	public synchronized void load() {
		DeadlinePersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.all().forEach(deadline -> deadlines.put(deadline.getKey(), deadline));
		if (!deadlines.isEmpty()) log.info("[Deadlines] {} deadlines were set when Yui stopped", deadlines.size());
	}

	@Override
	public @NotNull String getName() {
		return "RUN_DEADLINES";
	}

	@Override
	public @NotNull Collection<String> getDependencies() {
		return List.of("RESUME_JOURNEYS");
	}

	/**
	 * Registers Yui's own actions and times every deadline.
	 */
	@Override
	public synchronized @NotNull CompletableFuture<Void> start() {
		yuiActions.orderedStream().forEach(action -> add(action.getId(), action));
		running = true;
		deadlines.values().forEach(this::time);

		return CompletableFuture.completedFuture(null);
	}

	/**
	 * Registers an action, such as a plugin's, under its id; the deadlines that waited for it run.
	 *
	 * @param id     the qualified id, such as {@code onboarding:expire}
	 * @param action the action
	 * @return takes the action away again
	 * @throws IllegalArgumentException when the id is not one, or is taken
	 */
	public synchronized @NotNull AutoCloseable register(@NotNull String id, @NotNull DeadlineAction action) {
		add(id, action);
		if (running) deadlines.values().stream().filter(deadline -> deadline.getAction().equals(id)).toList().forEach(this::time);

		return () -> remove(id, action);
	}

	@Override
	public synchronized void set(@NotNull Deadline deadline) {
		deadlines.put(deadline.getKey(), deadline);
		keep(deadline);
		time(deadline);
	}

	@Override
	public synchronized boolean touch(@NotNull String key, @NotNull Instant dueAt) {
		Deadline current = deadlines.get(key);
		if (current == null) return false;

		set(current.withDueAt(dueAt));

		return true;
	}

	@Override
	public synchronized boolean cancel(@NotNull String key) {
		ScheduledJob timer = timers.remove(key);
		if (timer != null) timer.cancel();
		if (deadlines.remove(key) == null) return false;

		DeadlinePersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.remove(key);

		return true;
	}

	@Override
	public synchronized @NotNull Optional<Deadline> find(@NotNull String key) {
		return Optional.ofNullable(deadlines.get(key));
	}

	private void time(Deadline deadline) {
		ScheduledJob before = timers.remove(deadline.getKey());
		if (before != null) before.cancel();
		if (!running) return;

		timers.put(deadline.getKey(), scheduler.at("pass the deadline " + deadline.getKey(), deadline.getDueAt(), () -> pass(deadline)));
	}

	private void pass(Deadline deadline) {
		DeadlineAction action = taken(deadline);
		if (action == null) return;

		log.debug("[Deadlines] {} passed: {} for {}", deadline.getKey(), deadline.getAction(), deadline.getSubject());
		action.run(deadline);
	}

	// Takes a deadline that passed out, unless it changed meanwhile or its action is not there to run it.
	private synchronized @Nullable DeadlineAction taken(Deadline deadline) {
		if (!deadline.equals(deadlines.get(deadline.getKey()))) return null;

		timers.remove(deadline.getKey());
		DeadlineAction action = actions.get(deadline.getAction());
		if (action == null) {
			log.info("[Deadlines] {} passed, and waits for its action {}", deadline.getKey(), deadline.getAction());
			return null;
		}

		cancel(deadline.getKey());

		return action;
	}

	private void add(String id, DeadlineAction action) {
		if (!ID.matcher(id).matches()) throw new IllegalArgumentException("The deadline action " + id + " has no valid id");
		if (actions.putIfAbsent(id, action) != null) throw new IllegalArgumentException("The deadline action " + id + " is taken");
	}

	private synchronized void remove(String id, DeadlineAction action) {
		actions.remove(id, action);
	}

	private void keep(Deadline deadline) {
		DeadlinePersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.save(deadline);
	}
}
