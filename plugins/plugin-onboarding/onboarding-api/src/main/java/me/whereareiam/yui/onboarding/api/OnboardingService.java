package me.whereareiam.yui.onboarding.api;

import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Onboarding of the members of Yui's guild: a member picks their languages in a conversation with Yui and, at the
 * end, is verified and gets the verified role. Being verified is a fact Onboarding keeps in its own table and answers
 * to Yui as a fact source, so it outlives the role: a member who rejoins gets the role back without onboarding again.
 *
 * <pre>{@code
 * if (!onboarding.isVerified(member.getIdLong())) onboarding.start(member.getIdLong(), null);
 * }</pre>
 */
public interface OnboardingService {
	/**
	 * @param member a user id
	 * @return whether the member finished onboarding and was not reset since
	 */
	boolean isVerified(long member);

	/**
	 * Starts onboarding for a member who is not verified and not onboarding.
	 *
	 * @param member    the member's user id
	 * @param initiator who started it by hand, or null when Yui did
	 * @return what happened
	 */
	@NotNull CompletableFuture<Start> start(long member, @Nullable Long initiator);

	/**
	 * Asks a verified member some steps of onboarding again, such as a plugin's step they never saw: a conversation opens
	 * as for onboarding, only the named steps and the end are taken, and the member stays verified. A member who is not
	 * verified onboards in full instead, the named steps among the others.
	 *
	 * <pre>{@code
	 * onboarding.ask(member, Set.of("interests"));
	 * }</pre>
	 *
	 * @param member the member's user id
	 * @param steps  the ids of the steps to ask, at least one
	 * @return what happened; {@link Start#STARTED} once the conversation opened
	 */
	@NotNull CompletableFuture<Start> ask(long member, @NotNull Set<String> steps);

	/**
	 * Asks a step once of every verified member of the guild who was never asked it, such as a plugin's step added after
	 * they onboarded, through {@link #ask}. Every step a member enters counts as asked, in their onboarding or asked
	 * again, so nobody is asked twice, whether they answered or not.
	 *
	 * <pre>{@code
	 * if (settings.getEarlierMembers() == EarlierMembers.ASK_ONCE) onboarding.askOnce("interests");
	 * }</pre>
	 *
	 * @param step the step's id
	 */
	void askOnce(@NotNull String step);

	/**
	 * Shows a step's content on the member's onboarding message, the one message every step of the journey edits,
	 * whichever plugin the step comes from.
	 *
	 * <pre>{@code
	 * onboarding.show(member, embed, List.of(ActionRow.of(menu), ActionRow.of(next)));
	 * }</pre>
	 *
	 * @param member     the member's user id
	 * @param content    what the step says
	 * @param components its menus and buttons, or none
	 * @return false when the member is not in onboarding
	 */
	@NotNull CompletableFuture<Boolean> show(long member, @NotNull MessageEmbed content, @NotNull List<ActionRow> components);

	/**
	 * What {@link #start} did.
	 */
	enum Start {
		/**
		 * A conversation opened and the journey runs.
		 */
		STARTED,
		/**
		 * The member is verified already; Yui gives them the role when they join.
		 */
		VERIFIED,
		/**
		 * The member is in onboarding already.
		 */
		RUNNING,
		/**
		 * The member is a bot or not in Yui's guild, or no conversation could be opened.
		 */
		REFUSED
	}
}
