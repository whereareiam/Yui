package me.whereareiam.yui.posts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

/**
 * The message a kept post stands in.
 */
@Getter
@Entity
@Table(name = "posts_messages")
@NoArgsConstructor
@AllArgsConstructor
public class PostMessageEntity {
	@Id
	@Column(name = "post_id", length = 128)
	private @Nullable String postId;

	@Column(name = "channel_id")
	private long channelId;

	@Column(name = "message_id")
	private long messageId;

	/**
	 * A digest of what the message shows, to tell whether a post changed.
	 */
	@Column(length = 64)
	private @Nullable String digest;
}
