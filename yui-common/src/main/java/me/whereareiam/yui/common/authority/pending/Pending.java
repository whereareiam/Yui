package me.whereareiam.yui.common.authority.pending;

import lombok.Value;
import me.whereareiam.yui.common.authority.layout.ChannelLayout;
import me.whereareiam.yui.common.authority.role.RoleLayout;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * A change to Discord that waits for an operator.
 */
public sealed interface Pending {
	/**
	 * @return the channel or role it is about, by id
	 */
	long getId();

	/**
	 * @return the channel's or role's name, as shown when asking
	 */
	@NotNull String getName();

	/**
	 * Deleting a category or channel Yui made that is no longer in {@code channels/}.
	 */
	@Value
	class Deletion implements Pending {
		/**
		 * What Yui made.
		 */
		@NotNull ChannelLayout.Leftover leftover;

		@Override
		public long getId() {
			return leftover.getChannel();
		}

		@Override
		public @NotNull String getName() {
			return leftover.getName();
		}
	}

	/**
	 * Deleting a role Yui kept that is no longer in {@code roles/}.
	 */
	@Value
	class RoleDeletion implements Pending {
		/**
		 * What Yui kept.
		 */
		@NotNull RoleLayout.Leftover leftover;

		@Override
		public long getId() {
			return leftover.getRole();
		}

		@Override
		public @NotNull String getName() {
			return leftover.getName();
		}
	}

	/**
	 * Taking the overwrites Yui wrote, of members or of roles, when more members of a channel would lose access at once
	 * than the file allows.
	 */
	@Value
	class Take implements Pending {
		/**
		 * The channel, by id.
		 */
		long channel;

		/**
		 * Its name.
		 */
		@NotNull String name;

		/**
		 * The members who would lose access.
		 */
		@NotNull Set<Long> members;

		/**
		 * The roles whose overwrite Yui wrote would be taken with it, by which some of the members would lose access.
		 */
		@NotNull Set<Long> roles;

		@Override
		public long getId() {
			return channel;
		}
	}
}
