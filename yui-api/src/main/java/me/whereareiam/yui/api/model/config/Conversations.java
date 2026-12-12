package me.whereareiam.yui.api.model.config;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.conversation.config.ChannelOptions;
import me.whereareiam.yui.api.conversation.config.ThreadOptions;
import me.whereareiam.yui.api.conversation.config.VoiceOptions;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.ConversationType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * {@code conversations.yml}: which types of conversation this server allows, with Discord's own settings of a thread,
 * and how a conversation behaves when the code that opens it does not say otherwise: the settings every type shares,
 * and a group for each type that a call's group of the same type overrides field by field.
 *
 * <pre>{@code
 * types:
 *   thread:
 *     archive: 1h
 * defaults:
 *   via: [direct, thread, channel]
 *   close:
 *     idle: 15m
 *   thread:
 *     parent: "789..."
 *   channel:
 *     categories: ["123...", "456..."]
 *   voice:
 *     categories: ["321..."]
 *     empty: 1m
 * }</pre>
 */
@Getter
@Setter
public class Conversations {
	private @NotNull Types types;
	private @NotNull Defaults defaults;

	/**
	 * Whether this server allows each type, for plugins too; a type that is not enabled is skipped.
	 */
	@Getter
	@Setter
	public static class Types {
		private @NotNull Kind direct;
		private @NotNull ThreadKind thread;
		private @NotNull Kind channel;
		private @NotNull Kind voice;
	}

	/**
	 * Whether this server allows a type.
	 */
	@Getter
	@Setter
	public static class Kind {
		private boolean enabled;
	}

	/**
	 * Whether this server allows private threads, and Discord's settings of one: it archives a thread after
	 * {@code archive} without messages (1h, 24h, 3d or 1w); {@code invitable} lets members in it add others.
	 */
	@Getter
	@Setter
	public static class ThreadKind extends Kind {
		private @NotNull Duration archive;
		private boolean invitable;
	}

	/**
	 * How a conversation behaves unless the code that opens it says otherwise: what every type shares, and each type's
	 * group.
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
		private @NotNull Thread thread;
		private @NotNull Channel channel;
		private @NotNull Voice voice;
	}

	/**
	 * When a conversation closes: after {@code idle} without a message or a click in it, or {@code after} it opened,
	 * with a warning {@code warn} before. A value left out never closes it that way. Each of {@code remind} after the
	 * last message or click, a reminder is posted that names when it closes. A voice conversation never closes on
	 * {@code idle} and gets no reminders, since talking in it leaves no messages; it closes once it stood empty instead.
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

	/**
	 * A private thread: the channel it is made under.
	 */
	@Getter
	@Setter
	public static class Thread {
		private @Nullable ChannelRef parent;

		/**
		 * @param call what a call names
		 * @return this group, with the parent the call names in place of its own
		 */
		public @NotNull Thread with(@NotNull ThreadOptions call) {
			Thread merged = new Thread();
			merged.setParent(call.getParent() == null ? parent : call.getParent());

			return merged;
		}
	}

	/**
	 * A temporary text channel: the categories it is made in, tried in order, 50 channels each, and whom it lets in
	 * besides its people and staff, as Authority keeps it.
	 */
	@Getter
	@Setter
	public static class Channel {
		private @NotNull List<CategoryRef> categories = List.of();
		private @NotNull List<AccessEntry> access = List.of();

		/**
		 * @param call what a call names
		 * @return this group, with the category and the entries the call names in place of its own
		 */
		public @NotNull Channel with(@NotNull ChannelOptions call) {
			Channel merged = new Channel();
			merged.take(this, call.getCategory(), call.getAccess());

			return merged;
		}

		// The categories and entries of the file's group, each replaced by what a call names: one category, or entries.
		protected void take(@NotNull Channel file, @Nullable CategoryRef category, @Nullable List<AccessEntry> entries) {
			categories = category == null ? file.getCategories() : List.of(category);
			access = entries == null ? file.getAccess() : List.copyOf(entries);
		}
	}

	/**
	 * A temporary voice channel: as a channel, and the most members it takes at once, 1 to 99 or 0 for no limit, and
	 * how long it stands empty, with nobody in it, before it closes; left out, it never closes that way.
	 */
	@Getter
	@Setter
	public static class Voice extends Channel {
		private int limit;
		private @Nullable Duration empty;

		/**
		 * @param call what a call names
		 * @return this group, with each setting the call names in place of its own
		 */
		public @NotNull Voice with(@NotNull VoiceOptions call) {
			Voice merged = new Voice();
			merged.take(this, call.getCategory(), call.getAccess());
			merged.setLimit(Objects.requireNonNullElse(call.getLimit(), limit));
			merged.setEmpty(call.getEmpty() == null ? empty : call.getEmpty());

			return merged;
		}
	}
}
