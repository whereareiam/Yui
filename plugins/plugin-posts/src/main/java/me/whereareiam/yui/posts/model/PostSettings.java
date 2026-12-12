package me.whereareiam.yui.posts.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.posts.api.type.PostKind;
import me.whereareiam.yui.posts.api.type.PostStyle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One post of a file in {@code posts/}, by its name; its texts are {@code title}, {@code description} and
 * {@code image}, an image's link, under the same name in {@code messages/<locale>/posts/}, in the file of the same
 * path.
 *
 * <pre>{@code
 * rules:
 *   channel: "1208892091506237502"
 *   kind: kept
 *   translate: true
 *
 * chat-guide:
 *   channel: "856839365938118701"
 *   kind: newest
 *   newest:
 *     after: 15
 *     quiet: 2m
 * }</pre>
 */
@Getter
public class PostSettings {
	/**
	 * The channel it is posted in, an Atlas name or an id.
	 */
	private final @NotNull ChannelRef channel;
	private final @NotNull PostKind kind;

	/**
	 * Whether the post carries the button that shows it to a member in their language.
	 */
	private final boolean translate;

	private final @NotNull PostStyle style;

	private final @NotNull Newest newest;

	@JsonCreator
	public PostSettings(
			@JsonProperty("channel") @NotNull ChannelRef channel,
			@JsonProperty("kind") @Nullable PostKind kind,
			@JsonProperty("translate") boolean translate,
			@JsonProperty("style") @Nullable PostStyle style,
			@JsonProperty("newest") @Nullable Newest newest
	) {
		this.channel = channel;
		this.kind = kind == null ? PostKind.KEPT : kind;
		this.translate = translate;
		this.style = style == null ? PostStyle.PRIMARY : style;
		this.newest = newest == null ? new Newest() : newest;
	}

	/**
	 * When a post kept as the newest moves to the bottom: after {@code after} messages, once the channel was quiet for
	 * {@code quiet}. Defaults: 15 messages, 2 minutes.
	 */
	@Getter
	public static class Newest {
		private final int after;
		private final @NotNull Duration quiet;

		public Newest() {
			this(15, Duration.ofMinutes(2));
		}

		@JsonCreator
		public Newest(@JsonProperty("after") int after, @JsonProperty("quiet") @NotNull Duration quiet) {
			this.after = Math.max(1, after);
			this.quiet = quiet;
		}
	}
}
