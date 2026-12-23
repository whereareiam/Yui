package me.whereareiam.yui.common.conversation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.type.AccessChange;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.exception.ConversationRefusedException;
import me.whereareiam.yui.api.exception.ConversationRefusedException.Reason;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.closing.ConversationClosing;
import me.whereareiam.yui.common.conversation.held.KeptConversation;
import me.whereareiam.yui.common.conversation.held.OpenConversation;
import me.whereareiam.yui.common.conversation.venue.ConversationAccess;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Carries out what code changes on an open conversation: people let in and taken out, held to the purpose's limits,
 * whom else its channel lets in, and its closing paused, resumed or asked for, each kept in the ledger so it outlives a
 * restart. A channel or voice conversation's channel is kept again through Authority whenever who it lets in changes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConversationUpkeep {
	private final @NotNull ConversationLedger ledger;
	private final @NotNull ConversationClosing closing;
	private final @NotNull ConversationAccess access;

	public @NotNull CompletableFuture<Void> add(@NotNull OpenConversation conversation, long user, @NotNull ConversationPart part) {
		if (!conversation.isOpen()) return CompletableFuture.failedFuture(new IllegalStateException("The conversation is closed"));
		if (conversation.getType() == ConversationType.DIRECT)
			return CompletableFuture.failedFuture(new UnsupportedOperationException("Nobody joins a direct message"));

		boolean counted = conversation.asConversation().partOf(user).map(ConversationPart::isCounted).orElse(false);
		boolean newlyCounted = part.isCounted() && !counted;
		if (newlyCounted) {
			Optional<Reason> refusal = ledger.refusal(List.of(user), conversation.getPurpose(), conversation.getSetup().getLimit());
			if (refusal.isPresent())
				return CompletableFuture.failedFuture(new ConversationRefusedException(refusal.get(),
						user + " may not join a " + conversation.getPurpose() + " conversation now: " + refusal.get()));
		}

		return conversation.getVenue().getAdmit().apply(user).thenRun(() -> {
			conversation.put(user, part);
			keep(conversation);
			ledger.save(conversation);
			log.info("[Conversations] {} joined the {} conversation in {} as {}", user, conversation.getPurpose(),
					conversation.getChannel().getIdLong(), part.getId());
		});
	}

	public @NotNull CompletableFuture<Void> remove(@NotNull OpenConversation conversation, long user) {
		if (!conversation.isOpen() || conversation.asConversation().partOf(user).isEmpty()) return CompletableFuture.completedFuture(null);

		return conversation.getVenue().getDismiss().apply(user).thenCompose(ignored -> left(conversation, user));
	}

	/**
	 * Someone is no longer in it, such as a member who left the server; once nobody of a counted part is left, it
	 * closes.
	 */
	CompletableFuture<Void> left(OpenConversation conversation, long user) {
		if (conversation.asConversation().partOf(user).isEmpty()) return CompletableFuture.completedFuture(null);

		conversation.take(user);
		log.info("[Conversations] {} left the {} conversation in {}", user, conversation.getPurpose(),
				conversation.getChannel().getIdLong());
		if (!conversation.hasCounted()) return closing.close(conversation, ConversationClosedEvent.Reason.EMPTY);

		keep(conversation);
		ledger.save(conversation);

		return CompletableFuture.completedFuture(null);
	}

	/**
	 * Keeps a channel or voice conversation's channel with other entries of its code.
	 *
	 * @param conversation the conversation
	 * @param entries      the entries
	 * @return completes once Authority keeps it so, or failed when an entry cannot be bound
	 */
	public @NotNull CompletableFuture<Void> access(@NotNull KeptConversation conversation, @NotNull List<AccessEntry> entries) {
		if (!conversation.isOpen()) return CompletableFuture.failedFuture(new IllegalStateException("The conversation is closed"));

		try {
			access.keep(conversation, entries, AccessChange.CHOSEN);
		} catch (ConditionException exception) {
			return CompletableFuture.failedFuture(exception);
		}
		conversation.setAccess(entries);

		return CompletableFuture.completedFuture(null);
	}

	public void pause(@NotNull OpenConversation conversation) {
		if (!conversation.isOpen() || conversation.isClosingPaused()) return;

		conversation.setClosingPaused(true);
		closing.pause(conversation);
		ledger.save(conversation);
	}

	public void resume(@NotNull OpenConversation conversation) {
		if (!conversation.isOpen() || !conversation.isClosingPaused()) return;

		conversation.setClosingPaused(false);
		closing.watch(conversation);
		ledger.save(conversation);
	}

	public void closeIfQuiet(@NotNull OpenConversation conversation, @NotNull Duration within) {
		if (conversation.isOpen()) closing.closeIfQuiet(conversation, within);
	}

	public void touch(@NotNull OpenConversation conversation) {
		if (conversation.isOpen()) closing.touched(conversation);
	}

	// A channel or voice conversation's channel is kept again whenever who it lets in changes.
	private void keep(OpenConversation conversation) {
		if (conversation instanceof KeptConversation kept) access.keep(kept, AccessChange.CHOSEN);
	}
}
