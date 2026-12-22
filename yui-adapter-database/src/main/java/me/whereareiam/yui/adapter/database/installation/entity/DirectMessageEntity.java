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

/**
 * Which server a direct message belongs to.
 */
@Entity
@Getter
@Table(name = "yui_direct_messages")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class DirectMessageEntity {
	@Id
	@Column(name = "channel_id")
	private @NotNull Long channelId;
	@Column(name = "server_id", nullable = false)
	private @NotNull Long serverId;
}
