package me.whereareiam.yui.common.conversation;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.exception.ConversationRefusedException.Reason;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The conversations Yui has open, and when each member's last one of a purpose closed: what the limits of a purpose
 * are checked against. Every open conversation is kept in the database, where Yui has one, so that after a restart the
 * ledger holds what an earlier run left open until its purpose takes it up again or it is closed.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConversationLedger {
	private final Set<OpenConversation> open = ConcurrentHashMap.newKeySet();
	private final Map<Key, Instant> closed = new ConcurrentHashMap<>();
	// What an earlier run kept open, by channel, until its purpose opens it again or it is closed.
	private final Map<Long, ConversationPersistence.Stored> left = new ConcurrentHashMap<>();
	private final @NotNull ObjectProvider<ConversationPersistence> persistence;
	private final @NotNull Clock clock;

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
	 * Takes the member's kept conversation of the purpose, if an earlier run left one.
	 */
	Optional<ConversationPersistence.Stored> claim(long member, String purpose) {
		Optional<ConversationPersistence.Stored> found = left.values().stream()
				.filter(stored -> stored.getPurpose().equals(purpose) && stored.getMembers().contains(member))
				.findFirst();
		found.ifPresent(stored -> left.remove(stored.getChannel()));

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
				.filter(conversation -> conversation.getMembers().contains(member))
				.findFirst();
	}

	Optional<OpenConversation> byChannel(long channel) {
		return open.stream().filter(conversation -> conversation.getChannel().getIdLong() == channel).findFirst();
	}

	List<OpenConversation> of(long member) {
		return open.stream().filter(conversation -> conversation.getMembers().contains(member)).toList();
	}

	List<OpenConversation> all() {
		return List.copyOf(open);
	}

	/**
	 * @return why a new conversation of the purpose may not open for one of the members, if it may not
	 */
	Optional<Reason> refusal(Collection<Long> members, String purpose, Conversations.Limit limit) {
		for (long member : members) {
			long count = open.stream()
					.filter(conversation -> conversation.getPurpose().equals(purpose))
					.filter(conversation -> conversation.getMembers().contains(member))
					.count();
			if (limit.getOpen() > 0 && count >= limit.getOpen()) return Optional.of(Reason.LIMIT);

			Instant last = closed.get(new Key(member, purpose));
			if (last != null && limit.getCooldown() != null
					&& last.plusSeconds(limit.getCooldown().getSeconds()).isAfter(clock.instant()))
				return Optional.of(Reason.COOLDOWN);
		}

		return Optional.empty();
	}

	void add(OpenConversation conversation) {
		open.add(conversation);

		ConversationPersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.save(new ConversationPersistence.Stored(conversation.getChannel().getIdLong(),
				conversation.getPurpose(), conversation.getType(), conversation.getMembers(), clock.instant()));
	}

	/**
	 * @return false when it was not open, closed already by another call
	 */
	boolean remove(OpenConversation conversation) {
		if (!open.remove(conversation)) return false;

		Instant now = clock.instant();
		conversation.getMembers().forEach(member -> closed.put(new Key(member, conversation.getPurpose()), now));

		ConversationPersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.remove(conversation.getChannel().getIdLong());

		return true;
	}

	private record Key(long member, String purpose) {
	}
}
