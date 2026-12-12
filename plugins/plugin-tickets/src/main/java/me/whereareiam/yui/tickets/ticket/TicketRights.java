package me.whereareiam.yui.tickets.ticket;

import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.authority.ChannelAccess;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Who may do what in a ticket, from the level the topic's access gives a member in its thread: {@code moderate} does
 * everything; {@code write} helps, and does what a ticket needs until someone claims it, after which only the claimer
 * and moderators do; {@code read} may join. Openers close and reopen their ticket.
 */
@Component
@RequiredArgsConstructor
public class TicketRights {
	private final @NotNull ChannelAccess access;

	/**
	 * @param ticket the ticket
	 * @param member the member, by user id
	 * @return where the member stands in it now
	 */
	public @NotNull CompletableFuture<Standing> of(@NotNull TicketEntity ticket, long member) {
		return access.level(ticket.getChannelId(), member)
				.thenApply(level -> new Standing(level.orElse(null), ticket.getOpeners().contains(member), ticket.getClaimerId(), member));
	}

	/**
	 * Where one member stands in a ticket: their level by its topic's access, whether they opened it, and who claimed it.
	 */
	@Value
	public static class Standing {
		@Nullable AccessLevel level;
		boolean opener;
		@Nullable Long claimer;
		long member;

		/**
		 * @return whether the member moderates the ticket's topic
		 */
		public boolean moderates() {
			return level == AccessLevel.MODERATE;
		}

		/**
		 * @return whether the member helps with the ticket's topic, moderating it included
		 */
		public boolean helps() {
			return level == AccessLevel.WRITE || moderates();
		}

		/**
		 * @return whether the member may claim, move, add and remove people and close: a moderator, the claimer, or a
		 * helper while nobody claimed it
		 */
		public boolean acts() {
			if (moderates()) return true;
			if (claimer != null) return claimer == member;

			return helps();
		}

		/**
		 * @return whether the member may claim it now
		 */
		public boolean claims() {
			return claimer == null && helps();
		}

		/**
		 * @return whether the member may close it, or open it again: an opener or one who acts
		 */
		public boolean closes() {
			return opener || acts();
		}

		/**
		 * @return whether the member may join it: the topic lets them read it
		 */
		public boolean joins() {
			return level == AccessLevel.READ;
		}
	}
}
