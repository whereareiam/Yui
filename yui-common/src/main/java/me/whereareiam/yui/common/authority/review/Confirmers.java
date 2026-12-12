package me.whereareiam.yui.common.authority.review;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.conditia.model.Situation;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.PermissionParts;
import net.dv8tion.jda.api.entities.Member;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * Who may confirm or decline a waiting change: {@code authority.yml}'s {@code confirmers}, bound when the file is read.
 */
@Component
@RequiredArgsConstructor
public class Confirmers {
	private final @NotNull Conditions conditions;
	private volatile @Nullable DeferredPlace place;

	/**
	 * Binds the list, in place of the one before.
	 *
	 * @throws me.whereareiam.conditia.exception.ConditionException when it names an unknown condition or one about an
	 *                                                              interaction
	 */
	public void bind(@NotNull Requirements confirmers) {
		DeferredPlace bound = conditions.deferredPlace("channels.confirmers", confirmers, PermissionParts.ACTOR);
		DeferredPlace before = place;
		place = bound;
		if (before != null) before.close();
	}

	/**
	 * @param member the member who asks, in Yui's guild; {@code null} outside it
	 * @param user   who asks
	 * @return whether they may decide
	 */
	boolean allow(@Nullable Member member, @NotNull Fluctlight user) {
		DeferredPlace bound = place;
		if (bound == null || member == null) return false;

		Actor actor = new Actor(user.getUser(), member, user);

		return bound.check(Situation.of(PermissionParts.ACTOR, actor)).toCompletableFuture().join().passed();
	}
}
