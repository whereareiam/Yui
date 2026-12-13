package me.whereareiam.yui.common.conversation;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.exception.ConversationRefusedException.Reason;
import me.whereareiam.yui.api.limit.Limit;
import me.whereareiam.yui.api.limit.Limits;
import me.whereareiam.yui.api.limit.Subject;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.common.conversation.held.OpenConversation;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The conversations Yui has open: what the limits of a purpose are checked against, by the people of counted parts.
 * How many a member may have open is counted here; the wait after one closes is a stored cooldown of {@link Limits},
 * bucket {@code conversation:<purpose>}, so it outlives a restart. Every open conversation is kept in the database, where Yui has
 * one, so that after a restart the ledger holds what an earlier run left open until its purpose takes it up again or it
 * is closed.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConversationLedger {
	private final Set<OpenConversation> open = ConcurrentHashMap.newKeySet();
	// What an earlier run kept open, by channel, until its purpose takes it up or it is closed.
	private final Map<Long, ConversationPersistence.Stored> left = new ConcurrentHashMap<>();
	private final @NotNull ObjectProvider<ConversationPersistence> persistence;
	private final @NotNull Limits limits;

	/**
	 * Reads the conversations an earlier run kept, as Yui starts and before any plugin does.
	 */
	@PostConstruct
	public void load() {
		ConversationPersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.all().forEach(stored -> left.put(stored.getChannel(), stored));
		if (!left.isEmpty()) log.info("[Conversations] {} conversations were open when Yui stopped", left.size());
	}

	/**
	 * Takes every kept conversation of the purpose an earlier run left.
	 */
	List<ConversationPersistence.Stored> claim(String purpose) {
		List<ConversationPersistence.Stored> found = left.values().stream()
				.filter(stored -> stored.getPurpose().equals(purpose))
				.toList();
		found.forEach(stored -> left.remove(stored.getChannel()));

		return found;
	}

	/**
	 * Takes every kept conversation nobody claimed.
	 */
	List<ConversationPersistence.Stored> claimRest() {
		List<ConversationPersistence.Stored> rest = List.copyOf(left.values());
		left.clear();

		return rest;
	}

	/**
	 * Forgets a kept conversation whose channel is gone.
	 */
	void forget(ConversationPersistence.Stored stored) {
		ConversationPersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.remove(stored.getChannel());
	}

	Optional<OpenConversation> find(long member, String purpose) {
		return open.stream()
				.filter(conversation -> conversation.getPurpose().equals(purpose))
				.filter(conversation -> conversation.asConversation().partOf(member).map(ConversationPart::isCounted).orElse(false))
				.findFirst();
	}

	/**
	 * @param channel a channel, by id
	 * @return the open conversation held there
	 */
	public @NotNull Optional<OpenConversation> byChannel(long channel) {
		return open.stream().filter(conversation -> conversation.getChannel().getIdLong() == channel).findFirst();
	}

	/**
	 * @return the open conversations the user is in, whatever their part
	 */
	List<OpenConversation> with(long user) {
		return open.stream().filter(conversation -> conversation.asConversation().partOf(user).isPresent()).toList();
	}

	/**
	 * @return why the members may not be in one more conversation of the purpose, if they may not
	 */
	Optional<Reason> refusal(Collection<Long> members, String purpose, Conversations.Limit limit) {
		Optional<Limit> cooldown = cooldown(purpose, limit);
		for (long member : members) {
			long count = open.stream()
					.filter(conversation -> conversation.getPurpose().equals(purpose))
					.filter(conversation -> conversation.asConversation().partOf(member).map(ConversationPart::isCounted).orElse(false))
					.count();
			if (limit.getOpen() > 0 && count >= limit.getOpen()) return Optional.of(Reason.LIMIT);
			boolean waiting = cooldown.isPresent() && !limits.check(cooldown.get(), Subject.member(member)).allowed();
			if (waiting) return Optional.of(Reason.COOLDOWN);
		}

		return Optional.empty();
	}

	void add(OpenConversation conversation) {
		open.add(conversation);
		save(conversation);
	}

	/**
	 * Keeps what changed on an open conversation: its people or its paused closing.
	 */
	void save(OpenConversation conversation) {
		ConversationPersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.save(new ConversationPersistence.Stored(conversation.getChannel().getIdLong(),
				conversation.getPurpose(), conversation.getType(), conversation.getPeople(),
				conversation.isClosingPaused(), conversation.getOpenedAt()));
	}

	/**
	 * Takes a closing conversation out, and starts its counted people's cooldown.
	 *
	 * @param conversation the conversation
	 * @return false when it was not open, closed already by another call
	 */
	public boolean remove(@NotNull OpenConversation conversation) {
		if (!open.remove(conversation)) return false;

		cooldown(conversation.getPurpose(), conversation.getSetup().getLimit()).ifPresent(cooldown -> conversation.getPeople()
				.forEach((person, part) -> {
					if (part.isCounted()) limits.take(cooldown, Subject.member(person));
				}));

		ConversationPersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.remove(conversation.getChannel().getIdLong());

		return true;
	}

	// The wait after a member's conversation of the purpose closed, when the purpose has one.
	private static Optional<Limit> cooldown(String purpose, Conversations.Limit limit) {
		if (limit.getCooldown() == null || limit.getCooldown().getSeconds() <= 0) return Optional.empty();

		return Optional.of(Limit.cooldown("conversation:" + purpose, Duration.ofSeconds(limit.getCooldown().getSeconds())).stored());
	}
}
