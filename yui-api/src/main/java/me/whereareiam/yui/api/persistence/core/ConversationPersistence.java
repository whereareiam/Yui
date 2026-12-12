package me.whereareiam.yui.api.persistence.core;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import me.whereareiam.yui.api.type.ConversationType;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * Keeps the conversations Yui has open, so that the code that opened one takes it up again after Yui restarts instead
 * of opening a second.
 */
public interface ConversationPersistence {
	/**
	 * @param conversation the open conversation to keep
	 */
	void save(@NotNull Stored conversation);

	/**
	 * @param channel the conversation's channel, by id
	 */
	void remove(long channel);

	/**
	 * @return every kept conversation
	 */
	@NotNull List<Stored> all();

	/**
	 * One kept conversation.
	 */
	@Getter
	@ToString
	@EqualsAndHashCode
	@RequiredArgsConstructor
	final class Stored {
		/**
		 * Its channel, thread or direct message channel, by id.
		 */
		private final long channel;

		/**
		 * What it is for, such as {@code onboarding}.
		 */
		private final @NotNull String purpose;

		/**
		 * How it was opened.
		 */
		private final @NotNull ConversationType type;

		/**
		 * The members in it, by user id.
		 */
		private final @NotNull Set<Long> members;

		/**
		 * When it opened.
		 */
		private final @NotNull Instant openedAt;
	}
}
