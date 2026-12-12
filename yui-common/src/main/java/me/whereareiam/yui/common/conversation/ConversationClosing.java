package me.whereareiam.yui.common.conversation;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.common.message.ConversationMessages;
import me.whereareiam.yui.common.message.GeneratedConversationMessages;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Closes conversations: at once when code asks, and on their own {@code idle} after the last message or
 * {@code after} they opened, with the close warning {@code warn} before. A closing conversation's transcript is
 * made first, while its messages are still there.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConversationClosing {
	private static final ConversationMessages.Close MESSAGES = new GeneratedConversationMessages().close();

	private final @NotNull ConversationLedger ledger;
	private final @NotNull ConversationTranscript transcript;
	private final @NotNull ApplicationEventPublisher events;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "conversation-closing");
		thread.setDaemon(true);
		return thread;
	});
	private final Map<OpenConversation, ScheduledFuture<?>> idle = new ConcurrentHashMap<>();
	private final Map<OpenConversation, ScheduledFuture<?>> lifetime = new ConcurrentHashMap<>();

	/**
	 * Starts counting down a conversation's idle time and lifetime.
	 */
	void watch(OpenConversation conversation) {
		Duration after = conversation.getSetup().getClose().getAfter();
		if (after != null) lifetime.put(conversation, schedule(conversation, after, "open for " + after));

		touched(conversation);
	}

	/**
	 * A message arrived: the idle time starts again.
	 */
	void touched(OpenConversation conversation) {
		Duration wait = conversation.getSetup().getClose().getIdle();
		if (wait == null) return;

		ScheduledFuture<?> previous = idle.put(conversation, schedule(conversation, wait, "quiet for " + wait));
		if (previous != null) previous.cancel(false);
	}

	/**
	 * Closes a conversation now, without a warning.
	 */
	CompletableFuture<Void> close(OpenConversation conversation) {
		log.info("[Conversations] Closed the {} conversation of {}", conversation.getPurpose(), conversation.getMembers());
		forget(conversation);
		if (ledger.remove(conversation)) closed(conversation);

		return transcript.send(conversation).thenCompose(ignored -> conversation.shut());
	}

	/**
	 * Forgets a conversation whose channel is gone, without closing anything.
	 */
	void lost(OpenConversation conversation) {
		log.info("[Conversations] The {} conversation of {} lost its channel", conversation.getPurpose(), conversation.getMembers());
		forget(conversation);
		if (ledger.remove(conversation)) closed(conversation);
	}

	private void closed(OpenConversation conversation) {
		events.publishEvent(new ConversationClosedEvent(conversation));
	}

	private ScheduledFuture<?> schedule(OpenConversation conversation, Duration delay, String reason) {
		return scheduler.schedule(() -> closeWarned(conversation, reason), delay.getSeconds(), TimeUnit.SECONDS);
	}

	private void closeWarned(OpenConversation conversation, String reason) {
		log.info("[Conversations] The {} conversation of {} closes: it was {}",
				conversation.getPurpose(), conversation.getMembers(), reason);
		forget(conversation);
		Conversations.Close close = conversation.getSetup().getClose();
		if (close.getWarn() == null || close.getWarn().getSeconds() <= 0) {
			close(conversation);
			return;
		}

		warn(conversation, close.getWarn()).whenComplete((sent, error) ->
				scheduler.schedule(() -> close(conversation), close.getWarn().getSeconds(), TimeUnit.SECONDS));
	}

	private CompletableFuture<?> warn(OpenConversation conversation, Duration warn) {
		long member = conversation.getMembers().iterator().next();

		return conversation.getChannel().sendMessageEmbeds(embeds.warning()
						.setTitle(texts.resolve(MESSAGES.title(), member))
						.setDescription(texts.resolve(MESSAGES.description(warn.getSeconds()), member))
						.build())
				.submit()
				.exceptionally(error -> {
					log.debug("[Conversations] Could not warn before closing {}", conversation.getChannel(), error);
					return null;
				});
	}

	private void forget(OpenConversation conversation) {
		ScheduledFuture<?> waiting = idle.remove(conversation);
		if (waiting != null) waiting.cancel(false);

		ScheduledFuture<?> ending = lifetime.remove(conversation);
		if (ending != null) ending.cancel(false);
	}

	@PreDestroy
	void stop() {
		scheduler.shutdownNow();
	}
}
