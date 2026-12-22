package me.whereareiam.yui.adapter.database.server.entity.deadline;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.persistence.core.deadline.PromptPersistence;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * How far a prompt got, in its row of {@code yui_prompts}: whether its question was posted, and as which message, and
 * how many of its reminders were.
 */
@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromptProgressEmbeddable {
	@Column(nullable = false)
	private boolean asked;

	@Column(name = "message_id")
	private @Nullable Long message;

	@Column(nullable = false)
	private int reminded;

	/**
	 * @param stored the prompt whose progress the row keeps
	 */
	public PromptProgressEmbeddable(@NotNull PromptPersistence.Stored stored) {
		this.asked = stored.isAsked();
		this.message = stored.getMessage();
		this.reminded = stored.getReminded();
	}
}
