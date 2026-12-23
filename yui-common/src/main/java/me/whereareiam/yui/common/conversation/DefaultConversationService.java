package me.whereareiam.yui.common.conversation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.yui.api.authority.type.AccessChange;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.conversation.ThreadConversation;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.event.conversation.ConversationOpenedEvent;
import me.whereareiam.yui.api.exception.ConversationRefusedException;
import me.whereareiam.yui.api.exception.ConversationRefusedException.Reason;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.closing.ConversationClosing;
import me.whereareiam.yui.common.conversation.held.KeptConversation;
import me.whereareiam.yui.common.conversation.held.OpenConversation;
import me.whereareiam.yui.common.conversation.held.OpenThread;
import me.whereareiam.yui.common.conversation.open.ConversationOpeners;
import me.whereareiam.yui.common.conversation.venue.ConversationAccess;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import me.whereareiam.yui.common.conversation.venue.VenueChannels;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Opens a conversation by trying its setup's types in order, once the limits of its purpose allow one, and has
 * Authority keep a channel or voice conversation's channel. After a restart, {@link #resume} takes up the conversations
 * the ledger kept for a purpose, without a second greeting, kept again as a checked change, and {@link #closeUnclaimed}
 * closes the kept ones nobody took up.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultConversationService implements ConversationService {
	private final @NotNull ConversationOpeners openers;
	private final @NotNull ConversationMaker maker;
	private final @NotNull ConversationLedger ledger;
	private final @NotNull ConversationClosing closing;
	private final @NotNull ConversationAccess access;
	private final @NotNull ApplicationEventPublisher events;

	/**
	 * Closes every kept conversation that its purpose did not take up again, as it would have closed: its transcript
	 * first, then its channel the way its type closes. One whose channel is gone is forgotten.
	 *
	 * @return completes once each is closed or forgotten
	 */
	public @NotNull CompletableFuture<Void> closeUnclaimed() {
		List<ConversationPersistence.Stored> rest = ledger.claimRest();
		if (!rest.isEmpty()) log.info("[Conversations] Closing {} conversations kept from before the restart that nothing took up",
				rest.size());

		return CompletableFuture.allOf(rest.stream()
				.map(stored -> adopt(stored, ConversationOptions.none())
						.thenCompose(conversation -> {
							ledger.add(conversation);
							return closing.close(conversation, ConversationClosedEvent.Reason.CLOSED);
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
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationOptions options
	) {
		Optional<IllegalArgumentException> invalid = invalid(people, options);
		if (invalid.isPresent()) return CompletableFuture.failedFuture(invalid.get());

		Map<Long, ConversationPart> everyone = new LinkedHashMap<>(people);
		ConversationSetup setup = maker.setup(options, everyone.size());
		Optional<ConversationRefusedException> refusal = refusal(purpose, everyone, setup);
		if (refusal.isPresent()) return CompletableFuture.failedFuture(refusal.get());

		return attempt(purpose, everyone, setup, 0, null).thenCompose(venue -> {
			OpenConversation conversation = maker.fresh(purpose, everyone, venue, setup);
			log.info("[Conversations] Opened the {} conversation of {} as {} in {}", purpose, everyone.keySet(),
					conversation.getType(), conversation.getChannel().getIdLong());

			return opened(conversation).thenApply(OpenConversation::asConversation);
		});
	}

	@Override
	public @NotNull CompletableFuture<List<Conversation>> resume(
			@NotNull String purpose,
			@NotNull Function<ConversationPersistence.Stored, ConversationOptions> options
	) {
		List<CompletableFuture<@Nullable Conversation>> taken = ledger.claim(purpose).stream()
				.map(stored -> adopt(stored, options.apply(stored))
						.thenCompose(conversation -> {
							log.info("[Conversations] Took up the {} conversation in {} kept from before the restart",
									purpose, stored.getChannel());
							ledger.add(conversation);

							return kept(conversation, AccessChange.CHECKED);
						})
						.<@Nullable Conversation>thenApply(conversation -> {
							closing.watch(conversation);
							return conversation.asConversation();
						})
						.exceptionally(failed -> {
							log.info("[Conversations] The kept {} conversation in {} could not be taken up", purpose,
									stored.getChannel(), failed);
							ledger.forget(stored);

							return null;
						}))
				.toList();

		return CompletableFuture.allOf(taken.toArray(CompletableFuture[]::new))
				.thenApply(ignored -> taken.stream().map(CompletableFuture::join).filter(Objects::nonNull).toList());
	}

	@Override
	public @NotNull CompletableFuture<ThreadConversation> reopen(
			@NotNull String purpose,
			@NotNull ThreadChannel thread,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationOptions options
	) {
		if (ledger.byChannel(thread.getIdLong()).isPresent())
			return CompletableFuture.failedFuture(new IllegalStateException("The conversation in " + thread.getIdLong() + " is open"));
		Optional<IllegalArgumentException> invalid = invalid(people, options);
		if (invalid.isPresent()) return CompletableFuture.failedFuture(invalid.get());

		Map<Long, ConversationPart> everyone = new LinkedHashMap<>(people);
		ConversationSetup setup = maker.setup(options, everyone.size());
		Optional<ConversationRefusedException> refusal = refusal(purpose, everyone, setup);
		if (refusal.isPresent()) return CompletableFuture.failedFuture(refusal.get());

		return openers.of(ConversationType.THREAD).reopen(thread, everyone, setup).thenCompose(venue -> {
			OpenThread conversation = maker.reopened(purpose, everyone, venue, setup);
			log.info("[Conversations] Opened the {} conversation in {} again", purpose, thread.getIdLong());

			return opened(conversation).<ThreadConversation>thenApply(open -> open);
		});
	}

	@Override
	public @NotNull Optional<Conversation> find(long member, @NotNull String purpose) {
		return ledger.find(member, purpose).map(OpenConversation::asConversation);
	}

	@Override
	public @NotNull Optional<Conversation> findByChannel(long channel) {
		return ledger.byChannel(channel).map(OpenConversation::asConversation);
	}

	@Override
	public @NotNull CompletableFuture<Void> close(@NotNull Conversation conversation) {
		return ledger.byChannel(conversation.getChannel().getIdLong())
				.filter(open -> open.asConversation() == conversation)
				.map(open -> closing.close(open, ConversationClosedEvent.Reason.CLOSED))
				.orElseGet(() -> CompletableFuture.completedFuture(null));
	}

	private <T extends OpenConversation> CompletableFuture<T> opened(T conversation) {
		ledger.add(conversation);

		return kept(conversation, AccessChange.CHOSEN).thenApply(open -> {
			closing.watch(open);
			events.publishEvent(new ConversationOpenedEvent(open.asConversation()));

			return open;
		});
	}

	// Has Authority keep a channel or voice conversation's channel; entries it cannot bind close the conversation again.
	private <T extends OpenConversation> CompletableFuture<T> kept(T conversation, AccessChange change) {
		try {
			if (conversation instanceof KeptConversation channel) access.keep(channel, change);
		} catch (ConditionException exception) {
			log.warn("[Conversations] The access of the {} conversation in {} is wrong; it closes", conversation.getPurpose(),
					conversation.getChannel().getIdLong(), exception);
			return closing.close(conversation, ConversationClosedEvent.Reason.CLOSED)
					.thenCompose(ignored -> CompletableFuture.failedFuture(exception));
		}

		return CompletableFuture.completedFuture(conversation);
	}

	private static Optional<IllegalArgumentException> invalid(Map<Long, ConversationPart> people, ConversationOptions options) {
		if (people.values().stream().noneMatch(ConversationPart::isCounted))
			return Optional.of(new IllegalArgumentException("A conversation needs someone it is for"));
		Integer limit = options.getVoice().getLimit();
		if (limit != null && !VenueChannels.validLimit(limit))
			return Optional.of(new IllegalArgumentException("A member limit is 0 to 99, not " + limit));

		return Optional.empty();
	}

	private Optional<ConversationRefusedException> refusal(String purpose, Map<Long, ConversationPart> people, ConversationSetup setup) {
		List<Long> counted = people.entrySet().stream()
				.filter(person -> person.getValue().isCounted())
				.map(Map.Entry::getKey)
				.toList();

		return ledger.refusal(counted, purpose, setup.getLimit()).map(reason -> {
			log.info("[Conversations] No {} conversation for {}: {}", purpose, counted, reason);
			return new ConversationRefusedException(reason, "No " + purpose + " conversation now: " + reason);
		});
	}

	private CompletableFuture<OpenConversation> adopt(ConversationPersistence.Stored stored, ConversationOptions options) {
		ConversationSetup setup = maker.setup(options, stored.getPeople().size());

		return openers.of(stored.getType()).adopt(stored, setup).thenApply(venue -> maker.kept(stored, venue, setup));
	}

	private CompletableFuture<ConversationVenue> attempt(
			String purpose,
			Map<Long, ConversationPart> people,
			ConversationSetup setup,
			int index,
			@Nullable Throwable last
	) {
		if (index >= setup.getVia().size()) {
			log.warn("[Conversations] No type of {} could open the {} conversation of {}", setup.getVia(), purpose, people.keySet());
			return CompletableFuture.failedFuture(new ConversationRefusedException(Reason.NO_TYPE,
					"No type of " + setup.getVia() + " could open a " + purpose + " conversation", last));
		}

		ConversationType type = setup.getVia().get(index);

		return openers.of(type).open(purpose, people, setup)
				.handle((venue, error) -> {
					if (error == null) return CompletableFuture.completedFuture(venue);

					log.debug("[Conversations] {} did not open for {}, trying the next type", type, purpose, error);
					return attempt(purpose, people, setup, index + 1, error);
				})
				.thenCompose(next -> next);
	}
}
