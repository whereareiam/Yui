package me.whereareiam.yui.common.conversation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.exception.ConversationRefusedException;
import me.whereareiam.yui.api.exception.ConversationRefusedException.Reason;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.closing.ConversationClosing;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Carries out what code changes on an open conversation: people let in and taken out, held to the purpose's limits,
 * and its closing paused, resumed or asked for, each kept in the ledger so it outlives a restart.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConversationUpkeep {
	private final @NotNull ConversationLedger ledger;
	private final @NotNull ConversationClosing closing;

	CompletableFuture<Void> add(OpenConversation conversation, long user, ConversationPart part) {
		if (!conversation.isOpen()) return CompletableFuture.failedFuture(new IllegalStateException("The conversation is closed"));
		if (conversation.getType() == ConversationType.DIRECT)
			return CompletableFuture.failedFuture(new UnsupportedOperationException("Nobody joins a direct message"));

		boolean newlyCounted = part.isCounted() && !conversation.partOf(user).map(ConversationPart::isCounted).orElse(false);
		if (newlyCounted) {
			Optional<Reason> refusal = ledger.refusal(List.of(user), conversation.getPurpose(), conversation.getSetup().getLimit());
			if (refusal.isPresent())
				return CompletableFuture.failedFuture(new ConversationRefusedException(refusal.get(),
						user + " may not join a " + conversation.getPurpose() + " conversation now: " + refusal.get()));
		}

		return conversation.getVenue().getAdmit().apply(user).thenRun(() -> {
			conversation.put(user, part);
			ledger.save(conversation);
			log.info("[Conversations] {} joined the {} conversation in {} as {}", user, conversation.getPurpose(),
					conversation.getChannel().getIdLong(), part.getId());
		});
	}

	CompletableFuture<Void> remove(OpenConversation conversation, long user) {
		if (!conversation.isOpen() || conversation.partOf(user).isEmpty()) return CompletableFuture.completedFuture(null);

		return conversation.getVenue().getDismiss().apply(user).thenCompose(ignored -> left(conversation, user));
	}

	/**
	 * Someone is no longer in it, such as a member who left the server; once nobody of a counted part is left, it
	 * closes.
	 */
	CompletableFuture<Void> left(OpenConversation conversation, long user) {
		if (conversation.partOf(user).isEmpty()) return CompletableFuture.completedFuture(null);

		conversation.take(user);
		log.info("[Conversations] {} left the {} conversation in {}", user, conversation.getPurpose(),
				conversation.getChannel().getIdLong());
		if (!conversation.hasCounted()) return closing.close(conversation, ConversationClosedEvent.Reason.EMPTY);

		ledger.save(conversation);

		return CompletableFuture.completedFuture(null);
	}

	void pause(OpenConversation conversation) {
		if (!conversation.isOpen() || conversation.isClosingPaused()) return;

		conversation.setClosingPaused(true);
		closing.pause(conversation);
		ledger.save(conversation);
	}

	void resume(OpenConversation conversation) {
		if (!conversation.isOpen() || !conversation.isClosingPaused()) return;

		conversation.setClosingPaused(false);
		closing.watch(conversation);
		ledger.save(conversation);
	}

	void closeIfQuiet(OpenConversation conversation, Duration within) {
		if (conversation.isOpen()) closing.closeIfQuiet(conversation, within);
	}

	void touch(OpenConversation conversation) {
		if (conversation.isOpen()) closing.touched(conversation);
	}
}
