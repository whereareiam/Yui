package me.whereareiam.yui.common.authority.review;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.permission.RequirementChecks;
import net.dv8tion.jda.api.interactions.Interaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Who may confirm or decline a waiting change: {@code authority.yml}'s {@code confirmers}, bound when the file is read.
 */
@Component
@RequiredArgsConstructor
public class Confirmers {
	private final @NotNull Conditions conditions;
	private final @NotNull RequirementChecks checks;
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
	 * @param interaction what the member who asks used
	 * @return whether they may decide; not before the list is bound
	 */
	@NotNull CompletableFuture<Boolean> allow(@NotNull Interaction interaction) {
		DeferredPlace bound = place;
		if (bound == null) return CompletableFuture.completedFuture(false);

		return checks.check(bound, interaction).thenApply(Verdict::passed);
	}
}
