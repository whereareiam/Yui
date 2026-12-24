package me.whereareiam.yui.onboarding.api;

import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.LongPredicate;

/**
 * Onboarding of the members of Yui's guild: a member picks their languages in a conversation with Yui and, at the
 * end, is verified, which roles may follow. Being verified is a fact Onboarding keeps in its own table, so it outlives
 * the roles: a member who rejoins gets them back without onboarding again.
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
	 * Says that a step of a plugin can be asked from now on, and of whom, for the members verified before the step was
	 * there. The server decides in Onboarding's settings whether they are: a step in a group with
	 * {@code earlier-members: ask-once} is asked once of every verified member who was never asked it, who has something
	 * to answer in it and whom the group's {@code when} holds for, together with the other steps offered as Yui starts.
	 * Every step a member enters counts as asked, so nobody is asked twice, whether they answered or not.
	 *
	 * <pre>{@code
	 * onboarding.offer("badges", member -> !badges.missing(member).isEmpty());
	 * }</pre>
	 *
	 * @param step the step's id
	 * @param open whether a member, by their user id, still has something to answer in the step
	 */
	void offer(@NotNull String step, @NotNull LongPredicate open);

	/**
	 * Reads the settings written with a step where Onboarding's settings list it, such as
	 * {@code - badges: { most: 3 }}. Read them as your plugin starts, so a mistake is found then, and each time the step
	 * needs them, since {@code /yui reload} may change them.
	 *
	 * <pre>{@code
	 * int most = onboarding.settings("badges", BadgesSettings.class).orElseGet(BadgesSettings::new).getMost();
	 * }</pre>
	 *
	 * @param step the step's id
	 * @param type what the settings are read as
	 * @return the settings; empty when the step is listed without any, or not listed
	 * @throws IllegalArgumentException when they do not fit the type, named by where they are written
	 */
	<T> @NotNull Optional<T> settings(@NotNull String step, @NotNull Class<T> type);

	/**
	 * Shows a step's message on the member's onboarding message, the one message every step of the journey edits,
	 * whichever plugin the step comes from: its text, embeds, menus and buttons replace what the step before showed. A
	 * step that asks over several pages hosts a dialog on it, placed by this.
	 *
	 * <pre>{@code
	 * onboarding.show(member, new MessageEditBuilder().setEmbeds(embed).setComponents(ActionRow.of(next)).build());
	 * dialogs.host(message -> onboarding.show(member, message), user, new BadgesDialog(member));
	 * }</pre>
	 *
	 * @param member  the member's user id
	 * @param message what the step shows
	 * @return false when the member is not in onboarding
	 */
	@NotNull CompletableFuture<Boolean> show(long member, @NotNull MessageEditData message);

	/**
	 * The label for the button of a step that goes on without an answer, the same in every step.
	 *
	 * @param member the member's user id
	 * @return the label, in the member's language
	 */
	@NotNull String notNow(long member);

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
