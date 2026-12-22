package me.whereareiam.yui.adapter.database.server.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A row of {@code yui_panel_messages}: the message a kept panel stands in.
 */
@Getter
@Entity
@AllArgsConstructor
@Table(name = "yui_panel_messages")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PanelMessageEntity {
	@Id
	@Column(name = "panel_id", nullable = false, length = 128)
	private @NotNull String panelId;

	@Column(name = "channel_id", nullable = false)
	private long channelId;

	@Column(name = "message_id", nullable = false)
	private long messageId;

	/**
	 * A digest of what the message shows, to tell whether the panel changed.
	 */
	@Column(length = 64)
	private @Nullable String digest;
}
