package me.whereareiam.yui.api.model.config;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.ConversationType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * {@code conversations.yml}: what each type of conversation needs and whether this server allows it, and how a
 * conversation behaves when the code that opens it does not say otherwise.
 *
 * <pre>{@code
 * types:
 *   thread:
 *     parent: "789..."
 *   channel:
 *     categories: ["123...", "456..."]
 * defaults:
 *   via: [direct, thread, channel]
 *   close:
 *     idle: 15m
 * }</pre>
 */
@Getter
@Setter
public class Conversations {
	private @NotNull Types types;
	private @NotNull Defaults defaults;

	/**
	 * Each type's own settings. A type that is not enabled is skipped, for plugins too.
	 */
	@Getter
	@Setter
	public static class Types {
		private @NotNull Direct direct;
		private @NotNull Thread thread;
		private @NotNull Channel channel;
	}

	@Getter
	@Setter
	public static class Direct {
		private boolean enabled;
	}

	/**
	 * Private threads under {@code parent}. Discord archives one after {@code archive} without messages (1h, 24h, 3d
	 * or 1w); {@code invitable} lets members in it add others.
	 */
	@Getter
	@Setter
	public static class Thread {
		private boolean enabled;
		private @Nullable ChannelRef parent;
		private @NotNull Duration archive;
		private boolean invitable;
	}

	/**
	 * Temporary channels in {@code categories}, tried in order, 50 channels each.
	 */
	@Getter
	@Setter
	public static class Channel {
		private boolean enabled;
		private @NotNull List<CategoryRef> categories;
	}

	/**
	 * How a conversation behaves unless the code that opens it says otherwise.
	 */
	@Getter
	@Setter
	public static class Defaults {
		private @NotNull List<ConversationType> via;
		private boolean mention;
		private @NotNull List<RoleRef> staff;
		private @NotNull Close close;
		private @NotNull Limit limit;
		private @NotNull Transcript transcript;
	}

	/**
	 * When a conversation closes: after {@code idle} without a message or a click in it, or {@code after} it opened,
	 * with a warning {@code warn} before. A value left out never closes it that way. Each of {@code remind} after the
	 * last message or click, a reminder is posted that names when it closes.
	 */
	@Getter
	@Setter
	public static class Close {
		private @Nullable Duration idle;
		private @Nullable Duration after;
		private @Nullable Duration warn;
		private @NotNull List<Duration> remind = List.of();
	}

	/**
	 * How many conversations of one purpose a member may have open at once, and how long after one closes the next
	 * may open.
	 */
	@Getter
	@Setter
	public static class Limit {
		private int open;
		private @Nullable Duration cooldown;
	}

	/**
	 * Where a closed conversation's messages go: an audit entry {@code conversation.transcript}, and the members.
	 */
	@Getter
	@Setter
	public static class Transcript {
		private boolean audit;
		private boolean member;
	}
}
