package me.whereareiam.yui.api.limit;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;
import org.jetbrains.annotations.NotNull;

/**
 * Whose window of a {@link Limit} {@link Limits} keeps: a member's own, or one shared by everyone who draws on it,
 * such as an agent's budget for the whole server. A shared subject is named like a bucket, a plugin's with its id.
 *
 * <pre>{@code
 * limits.take(tokens, Subject.member(user.getIdLong()), spent);
 * limits.take(tokens, Subject.shared("assistant:agent:" + agent), spent);
 * }</pre>
 */
public sealed interface Subject {
	/**
	 * The longest name of a shared subject, as the database keeps it.
	 */
	int NAME_LENGTH = 128;

	/**
	 * @param id the member's user id
	 * @return the member's own subject
	 */
	static @NotNull Member member(long id) {
		return new Member(id);
	}

	/**
	 * @param name what the subject is, named like a bucket
	 * @return the subject everyone who names it shares
	 * @throws IllegalArgumentException when the name is blank or too long
	 */
	static @NotNull Shared shared(@NotNull String name) {
		if (name.isBlank() || name.length() > NAME_LENGTH)
			throw new IllegalArgumentException("A shared subject is named in 1 to " + NAME_LENGTH + " characters: " + name);

		return new Shared(name);
	}

	/**
	 * A member's own window.
	 */
	@Value
	@AllArgsConstructor(access = AccessLevel.PRIVATE)
	class Member implements Subject {
		/**
		 * The member's user id.
		 */
		long id;
	}

	/**
	 * A window shared by everyone who names it.
	 */
	@Value
	@AllArgsConstructor(access = AccessLevel.PRIVATE)
	class Shared implements Subject {
		/**
		 * What the subject is, named like a bucket.
		 */
		@NotNull String name;
	}
}
