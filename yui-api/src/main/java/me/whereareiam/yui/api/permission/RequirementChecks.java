package me.whereareiam.yui.api.permission;

import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.result.Verdict;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.interactions.Interaction;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

/**
 * Checks a place's requirements against who acts there. Yui builds the {@link Actor} (the user, their membership of
 * Yui's guild, also in a direct message or another server, and what Yui knows of them) and the situation of
 * {@link PermissionParts} in one way for every caller, and never waits on Discord: the result completes once the
 * member is found and the conditions answered.
 *
 * <pre>{@code
 * checks.check(place, event).thenAccept(verdict -> {
 *     if (verdict.passed()) open(event);
 *     else replies.warning(event, RequirementFailedException.reason(verdict, texts).orElse(MESSAGES.denied()));
 * });
 * }</pre>
 */
public interface RequirementChecks {
	/**
	 * Checks a member of Yui's guild, the actor alone, such as who may see a channel.
	 *
	 * @param place  requirements bound with {@link PermissionParts#ACTOR}
	 * @param member the member
	 * @return the verdict; fails when Discord could not say whether the user is a member
	 */
	@NotNull CompletableFuture<Verdict> check(@NotNull DeferredPlace place, @NotNull Member member);

	/**
	 * Checks a member known only by their user id, such as one whose fact changed, the actor alone. A user who is not in
	 * Yui's guild is checked without a membership.
	 *
	 * @param place  requirements bound with {@link PermissionParts#ACTOR}
	 * @param member the member's user id
	 * @return the verdict; fails when Yui is not in its guild, Discord does not know the user, or could not say whether
	 * they are a member
	 */
	@NotNull CompletableFuture<Verdict> check(@NotNull DeferredPlace place, long member);

	/**
	 * Checks the author of a message, the actor alone, wherever it was written.
	 *
	 * @param place   requirements bound with {@link PermissionParts#ACTOR}
	 * @param message the message
	 * @return the verdict; fails when Discord could not say whether the user is a member
	 */
	@NotNull CompletableFuture<Verdict> check(@NotNull DeferredPlace place, @NotNull Message message);

	/**
	 * Checks who used a command, button or menu, and where and how: the actor and the interaction.
	 *
	 * @param place       requirements bound with {@link PermissionParts#ACTOR} and {@link PermissionParts#INTERACTION}
	 * @param interaction the interaction
	 * @return the verdict; fails when Discord could not say whether the user is a member
	 */
	@NotNull CompletableFuture<Verdict> check(@NotNull DeferredPlace place, @NotNull Interaction interaction);
}
