package me.whereareiam.yui.common.conversation;

import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.event.conversation.ConversationOpenedEvent;
import me.whereareiam.yui.api.exception.ConversationRefusedException;
import me.whereareiam.yui.api.exception.ConversationRefusedException.Reason;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.open.ConversationOpener;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Opens a conversation by trying its setup's types in order, once the limits of its purpose allow one; a member who
 * already has one of that purpose open gets it back. After a restart, the first {@link #open} of a member's purpose
 * takes up the conversation the ledger kept for them, without a second greeting, and {@link #closeUnclaimed} closes the
 * kept ones nobody took up.
 */
@Slf4j
@Service
public class DefaultConversationService implements ConversationService {
	private final @NotNull ObjectProvider<Conversations> config;
	private final @NotNull ConversationLedger ledger;
	private final @NotNull ConversationClosing closing;
	private final @NotNull ApplicationEventPublisher events;
	private final Map<ConversationType, ConversationOpener> openers = new EnumMap<>(ConversationType.class);

	public DefaultConversationService(
			@NotNull ObjectProvider<Conversations> config,
			@NotNull ConversationLedger ledger,
			@NotNull ConversationClosing closing,
			@NotNull ApplicationEventPublisher events,
			@NotNull List<ConversationOpener> openers
	) {
		this.config = config;
		this.ledger = ledger;
		this.closing = closing;
		this.events = events;
		openers.forEach(opener -> this.openers.put(opener.type(), opener));
	}

	/**
	 * Closes every kept conversation that its purpose did not open again, as it would have closed: its transcript
	 * first, then its channel the way its type closes. One whose channel is gone is forgotten.
	 *
	 * @return completes once each is closed or forgotten
	 */
	public @NotNull CompletableFuture<Void> closeUnclaimed() {
		List<ConversationPersistence.Stored> rest = ledger.claimRest();
		if (!rest.isEmpty()) log.info("[Conversations] Closing {} conversations kept from before the restart that nothing took up",
				rest.size());

		return CompletableFuture.allOf(rest.stream()
				.map(stored -> openers.get(stored.getType())
						.adopt(stored, setup(stored, ConversationOptions.none()))
						.thenCompose(conversation -> {
							ledger.add(conversation);
							return closing.close(conversation);
						})
						.exceptionally(gone -> {
							ledger.forget(stored);
							return null;
						}))
				.toArray(CompletableFuture[]::new));
	}

	@Override
	public @NotNull CompletableFuture<Conversation> open(
			@NotNull String purpose,
			@NotNull Collection<Long> members,
			@NotNull ConversationOptions options
	) {
		if (members.isEmpty()) return CompletableFuture.failedFuture(new IllegalArgumentException("A conversation needs a member"));

		Optional<OpenConversation> existing = ledger.find(members.iterator().next(), purpose);
		if (existing.isPresent()) return CompletableFuture.completedFuture(existing.get());

		Optional<ConversationPersistence.Stored> kept = ledger.claim(members.iterator().next(), purpose);
		if (kept.isPresent())
			return openers.get(kept.get().getType()).adopt(kept.get(), setup(kept.get(), options))
					.<Conversation>thenApply(conversation -> {
						log.info("[Conversations] Took up the {} conversation of {} kept from before the restart", purpose, members);
						return opened(conversation);
					})
					.exceptionallyCompose(gone -> {
						log.info("[Conversations] The kept {} conversation of {} is gone; opening a new one", purpose, members);
						ledger.forget(kept.get());
						return open(purpose, members, options);
					});

		Set<Long> people = new LinkedHashSet<>(members);
		ConversationSetup setup = ConversationSetup.of(config.getObject(), options, people.size());
		Optional<Reason> refusal = ledger.refusal(people, purpose, setup.getLimit());
		if (refusal.isPresent()) {
			String message = "No " + purpose + " conversation now: " + refusal.get();
			log.info("[Conversations] No {} conversation for {}: {}", purpose, people, refusal.get());
			return CompletableFuture.failedFuture(new ConversationRefusedException(refusal.get(), message));
		}

		return attempt(purpose, people, setup, 0, null).thenApply(conversation -> {
			log.info("[Conversations] Opened the {} conversation of {} as {} in {}", purpose, people,
					conversation.getType(), conversation.getChannel().getIdLong());
			opened(conversation);
			events.publishEvent(new ConversationOpenedEvent(conversation));

			return conversation;
		});
	}

	private OpenConversation opened(OpenConversation conversation) {
		ledger.add(conversation);
		closing.watch(conversation);

		return conversation;
	}

	private ConversationSetup setup(ConversationPersistence.Stored stored, ConversationOptions options) {
		return ConversationSetup.of(config.getObject(), options, stored.getMembers().size());
	}

	private CompletableFuture<OpenConversation> attempt(
			String purpose,
			Set<Long> members,
			ConversationSetup setup,
			int index,
			@Nullable Throwable last
	) {
		if (index >= setup.getVia().size()) {
			log.warn("[Conversations] No type of {} could open the {} conversation of {}", setup.getVia(), purpose, members);
			return CompletableFuture.failedFuture(new ConversationRefusedException(Reason.NO_TYPE,
					"No type of " + setup.getVia() + " could open a " + purpose + " conversation", last));
		}

		ConversationType type = setup.getVia().get(index);

		return openers.get(type).open(purpose, members, setup)
				.handle((conversation, error) -> {
					if (error == null) return CompletableFuture.completedFuture(conversation);

					log.debug("[Conversations] {} did not open for {}, trying the next type", type, purpose, error);
					return attempt(purpose, members, setup, index + 1, error);
				})
				.thenCompose(next -> next);
	}

	@Override
	public @NotNull Optional<Conversation> find(long member, @NotNull String purpose) {
		return ledger.find(member, purpose).map(conversation -> conversation);
	}

	@Override
	public @NotNull CompletableFuture<Void> close(@NotNull Conversation conversation) {
		if (!(conversation instanceof OpenConversation open)) return CompletableFuture.completedFuture(null);

		return closing.close(open);
	}
}
