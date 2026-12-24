package me.whereareiam.yui.adapter.database.installation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;

/**
 * Which server sent a note, a message in a direct message.
 */
@Entity
@Getter
@Table(name = "yui_direct_notes")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class DirectNoteEntity {
	@Id
	@Column(name = "message_id")
	private @NotNull Long messageId;
	@Column(name = "server_id", nullable = false)
	private @NotNull Long serverId;
	@Column(name = "sent_at", nullable = false)
	private @NotNull Instant sentAt;
}
