package me.whereareiam.yui.adapter.database.server.entity.conversation;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.conversation.ConversationPart;
import org.jetbrains.annotations.NotNull;

/**
 * The part of one person in a conversation, in a row of {@code yui_conversation_people}.
 */
@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConversationPartEmbeddable {
	@Column(name = "part", nullable = false, length = 64)
	private @NotNull String part;

	@Column(nullable = false)
	private boolean counted;

	@Column(nullable = false)
	private boolean transcript;

	/**
	 * @param part the part the row keeps
	 */
	public ConversationPartEmbeddable(@NotNull ConversationPart part) {
		this.part = part.getId();
		this.counted = part.isCounted();
		this.transcript = part.isTranscript();
	}

	/**
	 * @return the part the row keeps
	 */
	public @NotNull ConversationPart toPart() {
		return ConversationPart.builder(part).counted(counted).transcript(transcript).build();
	}
}
