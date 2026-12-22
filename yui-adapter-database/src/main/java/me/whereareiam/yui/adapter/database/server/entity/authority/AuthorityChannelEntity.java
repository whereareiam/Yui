package me.whereareiam.yui.adapter.database.server.entity.authority;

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
 * A row of {@code yui_authority_channels}: a category or channel Yui made for a key of {@code channels/}.
 */
@Getter
@Entity
@AllArgsConstructor
@Table(name = "yui_authority_channels")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthorityChannelEntity {
	@Id
	@Column(name = "declared_key", nullable = false, length = 128)
	private @NotNull String key;

	@Column(name = "channel_id", nullable = false)
	private long channelId;
}
