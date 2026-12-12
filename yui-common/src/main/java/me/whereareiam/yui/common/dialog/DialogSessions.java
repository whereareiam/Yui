package me.whereareiam.yui.common.dialog;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.dialog.Dialog;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.Key;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * The open dialogs, by id. A dialog left for longer than Discord keeps its reply ends, and so does every dialog at a
 * restart: they are kept in memory only.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DialogSessions {
	/**
	 * What every component of a dialog carries: the dialog's id.
	 */
	static final Key<String> DIALOG = Key.of("dialog", String.class);

	/**
	 * Discord keeps an interaction's reply editable for 15 minutes.
	 */
	static final Duration IDLE = Duration.ofMinutes(15);

	private static final SecureRandom RANDOM = new SecureRandom();

	private final Map<String, RunningDialog<?>> open = new ConcurrentHashMap<>();
	private final ScheduledExecutorService sweeper = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "yui-dialogs");
		thread.setDaemon(true);

		return thread;
	});

	private final @NotNull InteractionService interactions;
	private final @NotNull Clock clock;

	@PostConstruct
	void start() {
		sweeper.scheduleWithFixedDelay(this::sweep, 1, 1, TimeUnit.MINUTES);
	}

	@PreDestroy
	void stop() {
		sweeper.shutdownNow();
	}

	<S> @NotNull RunningDialog<S> open(@NotNull Dialog<S> dialog, @NotNull Fluctlight user) {
		String id = Long.toString(RANDOM.nextLong() & Long.MAX_VALUE, 36);
		RunningDialog<S> running = new RunningDialog<>(id, dialog, user, clock.instant());
		open.put(id, running);
		log.debug("[Dialogs] Opened {} for {}", dialog.getClass().getSimpleName(), user.getId());

		return running;
	}

	/**
	 * @param event a click on one of a dialog's components
	 * @return the dialog it belongs to, when it is still open and the click is its user's
	 */
	@NotNull Optional<RunningDialog<?>> of(@NotNull GenericComponentInteractionCreateEvent event) {
		return interactions.getAttributes(event).get(DIALOG).flatMap(id -> of(id, event.getUser().getIdLong()));
	}

	/**
	 * @param id   a dialog's id
	 * @param user who acts on it
	 * @return the dialog, when it is still open and is that user's; using it counts as activity
	 */
	@NotNull Optional<RunningDialog<?>> of(@NotNull String id, long user) {
		Optional<RunningDialog<?>> running = Optional.<RunningDialog<?>>ofNullable(open.get(id))
				.filter(found -> found.getUser().getId() == user);
		running.ifPresent(found -> found.touch(clock.instant()));

		return running;
	}

	/**
	 * @param running a dialog
	 * @return what its next components carry; the ones it showed before are forgotten
	 */
	@NotNull ComponentAttributes attributes(@NotNull RunningDialog<?> running) {
		interactions.unbindAllByAttribute(DIALOG, running.getId());

		return ComponentAttributes.builder().put(DIALOG, running.getId()).build();
	}

	void end(@NotNull RunningDialog<?> running, @NotNull String how) {
		open.remove(running.getId());
		interactions.unbindAllByAttribute(DIALOG, running.getId());
		log.debug("[Dialogs] {} of {} {}", running.getDialog().getClass().getSimpleName(), running.getUser().getId(), how);
	}

	private void sweep() {
		Instant cutoff = clock.instant().minus(IDLE);
		open.values().stream()
				.filter(running -> running.getTouchedAt().isBefore(cutoff))
				.toList()
				.forEach(running -> end(running, "was left for too long"));
	}
}
