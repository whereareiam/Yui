package me.whereareiam.yui.api.conversation;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.jetbrains.annotations.NotNull;

/**
 * The part a person has in a {@link Conversation}, named by the code that opens it: whether the conversation is for
 * them, so limits count it and {@link ConversationService#find} finds it by them, and whether they get its transcript
 * when it closes. Everyone in it, whatever their part, is let into its thread or channel.
 *
 * <pre>{@code
 * static final ConversationPart OPENER = ConversationPart.builder("opener").counted(true).transcript(true).build();
 * static final ConversationPart HELPER = ConversationPart.builder("helper").build();
 *
 * conversations.open("tickets", Map.of(mara, OPENER, inna, HELPER), options);
 * }</pre>
 *
 * <p>Parts are values: two with the same id and meaning are the same part, also after Yui kept a conversation over a
 * restart.</p>
 */
@Getter
@ToString
@EqualsAndHashCode
public final class ConversationPart {
	/**
	 * Someone the conversation is for, who gets its transcript: the part of everyone in a conversation opened with a plain
	 * list of members.
	 */
	public static final @NotNull ConversationPart MEMBER = builder("member").counted(true).transcript(true).build();

	/**
	 * Names the part, such as {@code opener}; at most 64 characters.
	 */
	private final @NotNull String id;

	/**
	 * Whether the conversation is for them: limits and cooldowns count it, {@link ConversationService#find} finds it, and
	 * it closes once nobody of a counted part is left in it.
	 */
	private final boolean counted;

	/**
	 * Whether they get the transcript when it closes, if its transcript goes to members.
	 */
	private final boolean transcript;

	private ConversationPart(@NotNull String id, boolean counted, boolean transcript) {
		if (id.isBlank() || id.length() > 64) throw new IllegalArgumentException("A part's id has 1 to 64 characters: " + id);

		this.id = id;
		this.counted = counted;
		this.transcript = transcript;
	}

	/**
	 * @param id names the part
	 * @return a builder of a part that is neither counted nor sent the transcript until it says so
	 */
	public static @NotNull Builder builder(@NotNull String id) {
		return new Builder(id);
	}

	/**
	 * Builds a {@link ConversationPart}.
	 */
	@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
	public static final class Builder {
		private final String id;
		private boolean counted;
		private boolean transcript;

		/**
		 * @param counted whether the conversation is for them
		 * @return this builder
		 */
		public @NotNull Builder counted(boolean counted) {
			this.counted = counted;
			return this;
		}

		/**
		 * @param transcript whether they get the transcript
		 * @return this builder
		 */
		public @NotNull Builder transcript(boolean transcript) {
			this.transcript = transcript;
			return this;
		}

		public @NotNull ConversationPart build() {
			return new ConversationPart(id, counted, transcript);
		}
	}
}
