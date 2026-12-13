package me.whereareiam.yui.common.dialog.session;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.Key;
import me.whereareiam.yui.api.scheduler.Scheduler;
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

/**
 * The open dialogs, by id. A dialog in a reply left for longer than Discord keeps the reply ends, looked for once a
 * minute; a hosted dialog lasts as long as its message, so it ends only when its user is done or its owner ends it.
 * Every dialog ends at a restart: they are kept in memory only.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DialogSessions {
	/**
	 * What every component of a dialog carries: the dialog's id.
	 */
	public static final Key<String> DIALOG = Key.of("dialog", String.class);

	/**
	 * Discord keeps an interaction's reply editable for 15 minutes.
	 */
	public static final Duration IDLE = Duration.ofMinutes(15);

	private static final SecureRandom RANDOM = new SecureRandom();

	private final Map<String, RunningDialog<?>> open = new ConcurrentHashMap<>();
	private final @NotNull InteractionService interactions;
	private final @NotNull Scheduler scheduler;
	private final @NotNull Clock clock;

	@PostConstruct
	void schedule() {
		scheduler.every("end dialogs left for too long", Duration.ofMinutes(1), this::sweep);
	}

	public <S> @NotNull RunningDialog<S> open(@NotNull DialogKind<S> kind, @NotNull Fluctlight user) {
		String id = Long.toString(RANDOM.nextLong() & Long.MAX_VALUE, 36);
		RunningDialog<S> running = new RunningDialog<>(id, kind, user, clock.instant());
		open.put(id, running);
		log.debug("[Dialogs] Opened {} for {}", running.name(), user.getId());

		return running;
	}

	/**
	 * @param event a click on one of a dialog's components, which only the dialog's user gets this far with
	 * @return the dialog it belongs to, when it is still open
	 */
	public @NotNull Optional<RunningDialog<?>> of(@NotNull GenericComponentInteractionCreateEvent event) {
		return interactions.getAttributes(event).get(DIALOG).flatMap(this::of);
	}

	/**
	 * @param id a dialog's id
	 * @return the dialog, when it is still open; using it counts as activity
	 */
	public @NotNull Optional<RunningDialog<?>> of(@NotNull String id) {
		Optional<RunningDialog<?>> running = Optional.ofNullable(open.get(id));
		running.ifPresent(found -> found.touch(clock.instant()));

		return running;
	}

	/**
	 * @param running a dialog
	 * @return what its next components carry, for its user alone; the ones it showed before are forgotten
	 */
	public @NotNull ComponentAttributes attributes(@NotNull RunningDialog<?> running) {
		interactions.unbindAllByAttribute(DIALOG, running.getId());

		return ComponentAttributes.builder()
				.put(DIALOG, running.getId())
				.onlyFor(running.getUser().getId())
				.build();
	}

	/**
	 * Ends a dialog, once: a dialog that is over already stays as it is.
	 */
	public void end(@NotNull RunningDialog<?> running, @NotNull String how) {
		if (open.remove(running.getId()) == null) return;

		interactions.unbindAllByAttribute(DIALOG, running.getId());
		log.debug("[Dialogs] {} of {} {}", running.name(), running.getUser().getId(), how);
	}

	private void sweep() {
		Instant cutoff = clock.instant().minus(IDLE);
		open.values().stream()
				.filter(running -> running.getKind() instanceof DialogKind.Confirmed<?>)
				.filter(running -> running.getTouchedAt().isBefore(cutoff))
				.toList()
				.forEach(running -> end(running, "was left for too long"));
	}
}
