package me.whereareiam.yui.common.conversation.closing;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.common.conversation.ConversationLedger;
import me.whereareiam.yui.common.conversation.OpenConversation;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Closes conversations: at once when code asks, on their own {@code idle} after the last message or {@code after} they
 * opened, with the close warning {@code warn} before, and when code asked to close one that stays quiet. A message, or
 * Keep open on the warning, calls off a close that waits. A conversation whose closing is paused only closes when code
 * asks. A closing conversation's transcript is made first, while its messages are still there.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConversationClosing {
	private final @NotNull ConversationLedger ledger;
	private final @NotNull ConversationTranscript transcript;
	private final @NotNull ConversationWarning warning;
	private final @NotNull ApplicationEventPublisher events;
	private final @NotNull Clock clock;
	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "conversation-closing");
		thread.setDaemon(true);
		return thread;
	});
	private final Map<OpenConversation, Timers> timers = new ConcurrentHashMap<>();

	/**
	 * Starts counting down a conversation's idle time and what is left of its lifetime, unless its closing is paused.
	 *
	 * @param conversation the conversation
	 */
	public void watch(@NotNull OpenConversation conversation) {
		if (conversation.isClosingPaused()) return;

		me.whereareiam.yui.api.model.type.Duration after = conversation.getSetup().getClose().getAfter();
		if (after != null) {
			Duration left = Duration.between(clock.instant(), conversation.getOpenedAt().plusSeconds(after.getSeconds()));
			timers(conversation).lifetime(schedule(conversation, left.isNegative() ? Duration.ZERO : left, "open for " + after));
		}

		restartIdle(conversation);
	}

	/**
	 * A message arrived, or someone asked to keep it open: a close that waits is called off and the idle time starts
	 * again.
	 *
	 * @param conversation the conversation
	 */
	public void touched(@NotNull OpenConversation conversation) {
		Timers held = timers(conversation);
		held.quiet(null);
		withdraw(held);
		if (!conversation.isClosingPaused()) restartIdle(conversation);
	}

	/**
	 * Its closing is paused: nothing closes it on its own until it is watched again; a close asked by
	 * {@link #closeIfQuiet} stays.
	 *
	 * @param conversation the conversation
	 */
	public void pause(@NotNull OpenConversation conversation) {
		Timers held = timers(conversation);
		held.idle(null);
		held.lifetime(null);
		withdraw(held);
	}

	/**
	 * Closes it, without a warning, unless a message arrives within the time.
	 *
	 * @param conversation the conversation
	 * @param within       how long it waits
	 */
	public void closeIfQuiet(@NotNull OpenConversation conversation, @NotNull Duration within) {
		timers(conversation).quiet(scheduler.schedule(() -> {
			log.info("[Conversations] The {} conversation in {} closes: nobody wrote within {}",
					conversation.getPurpose(), conversation.getChannel().getIdLong(), within);
			close(conversation);
		}, within.toSeconds(), TimeUnit.SECONDS));
	}

	/**
	 * Closes a conversation now, without a warning.
	 *
	 * @param conversation the conversation
	 * @return completes once it is closed
	 */
	public @NotNull CompletableFuture<Void> close(@NotNull OpenConversation conversation) {
		log.info("[Conversations] Closed the {} conversation in {}", conversation.getPurpose(), conversation.getChannel().getIdLong());
		forget(conversation);
		if (ledger.remove(conversation)) closed(conversation);

		return transcript.send(conversation).thenCompose(ignored -> conversation.shut());
	}

	/**
	 * Forgets a conversation whose channel is gone, without closing anything.
	 *
	 * @param conversation the conversation
	 */
	public void lost(@NotNull OpenConversation conversation) {
		log.info("[Conversations] The {} conversation in {} lost its channel", conversation.getPurpose(),
				conversation.getChannel().getIdLong());
		forget(conversation);
		if (ledger.remove(conversation)) closed(conversation);
	}

	private void closed(OpenConversation conversation) {
		events.publishEvent(new ConversationClosedEvent(conversation));
	}

	private void restartIdle(OpenConversation conversation) {
		me.whereareiam.yui.api.model.type.Duration wait = conversation.getSetup().getClose().getIdle();
		if (wait == null) return;

		timers(conversation).idle(schedule(conversation, Duration.ofSeconds(wait.getSeconds()), "quiet for " + wait));
	}

	private ScheduledFuture<?> schedule(OpenConversation conversation, Duration delay, String reason) {
		return scheduler.schedule(() -> closeWarned(conversation, reason), delay.toSeconds(), TimeUnit.SECONDS);
	}

	private void closeWarned(OpenConversation conversation, String reason) {
		log.info("[Conversations] The {} conversation in {} closes: it was {}",
				conversation.getPurpose(), conversation.getChannel().getIdLong(), reason);
		Timers held = timers(conversation);
		held.idle(null);
		held.lifetime(null);
		Conversations.Close close = conversation.getSetup().getClose();
		if (close.getWarn() == null || close.getWarn().getSeconds() <= 0) {
			close(conversation);
			return;
		}

		CompletableFuture<@Nullable Message> posted = warning.post(conversation, close.getWarn());
		held.warned(scheduler.schedule(() -> close(conversation), close.getWarn().getSeconds(), TimeUnit.SECONDS), posted);
	}

	private void withdraw(Timers held) {
		CompletableFuture<@Nullable Message> posted = held.warned(null, null);
		if (posted != null) warning.withdraw(posted);
	}

	private Timers timers(OpenConversation conversation) {
		return timers.computeIfAbsent(conversation, ignored -> new Timers());
	}

	private void forget(OpenConversation conversation) {
		Timers held = timers.remove(conversation);
		if (held != null) held.cancel();
	}

	@PreDestroy
	void stop() {
		scheduler.shutdownNow();
	}

	/**
	 * The closes that wait for one conversation; setting one cancels the one it replaces.
	 */
	private static final class Timers {
		private @Nullable ScheduledFuture<?> idle;
		private @Nullable ScheduledFuture<?> lifetime;
		private @Nullable ScheduledFuture<?> quiet;
		private @Nullable ScheduledFuture<?> warned;
		private @Nullable CompletableFuture<@Nullable Message> warning;

		synchronized void idle(@Nullable ScheduledFuture<?> next) {
			cancel(idle);
			idle = next;
		}

		synchronized void lifetime(@Nullable ScheduledFuture<?> next) {
			cancel(lifetime);
			lifetime = next;
		}

		synchronized void quiet(@Nullable ScheduledFuture<?> next) {
			cancel(quiet);
			quiet = next;
		}

		/**
		 * @return the warning of the close it replaces, if one waited
		 */
		synchronized @Nullable CompletableFuture<@Nullable Message> warned(
				@Nullable ScheduledFuture<?> next,
				@Nullable CompletableFuture<@Nullable Message> posted
		) {
			CompletableFuture<@Nullable Message> previous = warned != null && !warned.isDone() ? warning : null;
			cancel(warned);
			warned = next;
			warning = posted;

			return previous;
		}

		synchronized void cancel() {
			idle(null);
			lifetime(null);
			quiet(null);
			cancel(warned);
		}

		private static void cancel(@Nullable ScheduledFuture<?> timer) {
			if (timer != null) timer.cancel(false);
		}
	}
}
