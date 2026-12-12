package me.whereareiam.yui.assistant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;

/**
 * A short note an agent keeps about a member.
 */
@Getter
@Entity
@Table(name = "assistant_notes")
@NoArgsConstructor
public class NoteEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private @Nullable Long id;

	@Column(length = 64)
	private @Nullable String agent;

	@Column(name = "member_id", length = 32)
	private @Nullable String memberId;

	@Column(length = 200)
	private @Nullable String note;

	@Column(name = "written_at")
	private @Nullable Instant writtenAt;

	/**
	 * @param agent     the agent's name
	 * @param memberId  the member it is about
	 * @param note      the note
	 * @param writtenAt when it was kept
	 */
	public NoteEntity(@NotNull String agent, @NotNull String memberId, @NotNull String note, @NotNull Instant writtenAt) {
		this.agent = agent;
		this.memberId = memberId;
		this.note = note;
		this.writtenAt = writtenAt;
	}
}
