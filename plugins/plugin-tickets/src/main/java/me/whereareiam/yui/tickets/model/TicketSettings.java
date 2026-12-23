package me.whereareiam.yui.tickets.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code plugins/tickets/settings.yml}: where a ticket opens when the channel it was asked in cannot hold threads, when
 * a quiet ticket closes, how many tickets a member may have open, and the embeds a ticket is drawn with. Yui reads the
 * file through the constructors marked {@code @JsonCreator}; the constructors without parameters hold the defaults.
 *
 * <pre>{@code
 * parent: tickets
 * close:
 *   idle: 3d
 *   warn: 1d
 *   solved: 1d
 * limit:
 *   open: 3
 * embeds:
 *   open: primary
 *   closed: { extends: secondary, color: "#000000" }
 * }</pre>
 */
@Getter
public class TicketSettings {
	/**
	 * The channel a ticket's thread opens under when the topic names none and it was asked for in a direct message, a
	 * voice channel or a forum, an Atlas name or an id; without it, {@code conversations.yml}'s
	 * {@code defaults.thread.parent}.
	 */
	private final @Nullable ChannelRef parent;

	private final @NotNull Close close;

	private final @NotNull Limit limit;

	private final @NotNull MessageEmbeds embeds;

	public TicketSettings() {
		this(null, new Close(), new Limit(), new MessageEmbeds());
	}

	@JsonCreator
	public TicketSettings(
			@JsonProperty("parent") @Nullable ChannelRef parent,
			@JsonProperty("close") @NotNull Close close,
			@JsonProperty("limit") @NotNull Limit limit,
			@JsonProperty("embeds") @NotNull MessageEmbeds embeds
	) {
		this.parent = parent;
		this.close = close;
		this.limit = limit;
		this.embeds = embeds;
	}

	/**
	 * When a ticket closes on its own: after {@code idle} without messages, with a warning {@code warn} before, which
	 * left out never close it that way; and {@code solved} after a helper asked whether it is solved and nobody
	 * answered.
	 */
	@Getter
	public static class Close {
		private final @Nullable Duration idle;
		private final @Nullable Duration warn;
		private final @NotNull Duration solved;

		public Close() {
			this(Duration.ofDays(3), Duration.ofDays(1), Duration.ofDays(1));
		}

		@JsonCreator
		public Close(
				@JsonProperty("idle") @Nullable Duration idle,
				@JsonProperty("warn") @Nullable Duration warn,
				@JsonProperty("solved") @NotNull Duration solved
		) {
			this.idle = idle;
			this.warn = warn;
			this.solved = solved;
		}
	}

	/**
	 * How many tickets a member may have open at once, as an opener, and how long after one closes the next may open.
	 */
	@Getter
	public static class Limit {
		private final int open;
		private final @Nullable Duration cooldown;

		public Limit() {
			this(3, null);
		}

		@JsonCreator
		public Limit(@JsonProperty("open") int open, @JsonProperty("cooldown") @Nullable Duration cooldown) {
			this.open = open;
			this.cooldown = cooldown;
		}
	}

	/**
	 * The embed each message is drawn with: one of {@code style/embeds.yml} by name, or one written in place. The texts
	 * of {@code messages/<locale>/} are shown where the embed has none of its own.
	 */
	@Getter
	public static class MessageEmbeds {
		/**
		 * The panel of an open ticket, the first message of its thread.
		 */
		private final @NotNull Embed open;

		/**
		 * The panel once the ticket is closed.
		 */
		private final @NotNull Embed closed;

		/**
		 * The message that says who closed the ticket and why.
		 */
		private final @NotNull Embed closing;

		public MessageEmbeds() {
			this(Embed.of("primary"), Embed.of("secondary"), Embed.of("secondary"));
		}

		@JsonCreator
		public MessageEmbeds(
				@JsonProperty("open") @NotNull Embed open,
				@JsonProperty("closed") @NotNull Embed closed,
				@JsonProperty("closing") @NotNull Embed closing
		) {
			this.open = open;
			this.closed = closed;
			this.closing = closing;
		}
	}
}
