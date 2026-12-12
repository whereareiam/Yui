package me.whereareiam.yui.assistant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.parley.model.chat.Utterance;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;

/**
 * One message of a member's own history with an agent, kept for agents of scope {@code member}, whose history no
 * channel holds.
 */
@Getter
@Entity
@Table(name = "assistant_turns")
@NoArgsConstructor
public class TurnEntity {
	/**
	 * The longest text kept of one message.
	 */
	public static final int TEXT_LENGTH = 4000;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private @Nullable Long id;

	@Column(length = 64)
	private @Nullable String agent;

	@Column(name = "member_id", length = 32)
	private @Nullable String memberId;

	@Column(name = "from_agent")
	private boolean fromAgent;

	@Column(length = 100)
	private @Nullable String speaker;

	@Column(name = "content", length = TEXT_LENGTH)
	private @Nullable String text;

	@Column(name = "written_at")
	private @Nullable Instant writtenAt;

	/**
	 * @param agent     the agent's name
	 * @param memberId  the member whose history it is
	 * @param utterance what was written and by whom; its text is cut to {@link #TEXT_LENGTH}
	 * @param writtenAt when
	 */
	public TurnEntity(@NotNull String agent, @NotNull String memberId, @NotNull Utterance utterance, @NotNull Instant writtenAt) {
		String written = utterance.getText();

		this.agent = agent;
		this.memberId = memberId;
		this.fromAgent = utterance.isFromAgent();
		this.speaker = utterance.getSpeaker().getName();
		this.text = written.length() > TEXT_LENGTH ? written.substring(0, TEXT_LENGTH) : written;
		this.writtenAt = writtenAt;
	}
}
