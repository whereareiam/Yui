package me.whereareiam.yui.interests.condition;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.interests.model.Group;
import me.whereareiam.yui.interests.model.Groups;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Checks a group's {@code requires} for a member through {@link RequirementChecks}. Each group's list is bound once for
 * the groups as read, and bound again when {@code /reload} reads other groups; an unknown condition stops the plugin with
 * the group's path.
 */
@Component
@RequiredArgsConstructor
public class GroupChecks {
	private final Conditions conditions;
	private final RequirementChecks checks;
	private final ObjectProvider<Groups> groups;
	private @Nullable Bound bound;

	/**
	 * Binds the groups as read now, so a mistake in one is found when the plugin starts.
	 */
	public void bind() {
		places();
	}

	/**
	 * @param group  a group's id
	 * @param member the member's user id
	 * @return whether the group is shown to the member, once its {@code requires} is checked; false for an unknown group
	 */
	public @NotNull CompletableFuture<Boolean> holds(@NotNull String group, long member) {
		DeferredPlace place = places().get(group);
		if (place == null) return CompletableFuture.completedFuture(false);

		return checks.check(place, member).thenApply(Verdict::passed);
	}

	@PreDestroy
	synchronized void close() {
		if (bound != null) bound.places().values().forEach(DeferredPlace::close);
		bound = null;
	}

	private synchronized Map<String, DeferredPlace> places() {
		Groups now = groups.getObject();
		if (bound != null && bound.groups() == now) return bound.places();

		Map<String, DeferredPlace> places = new LinkedHashMap<>();
		try {
			for (Map.Entry<String, Group> group : now.all().entrySet()) places.put(group.getKey(), place(group.getKey(), group.getValue()));
		} catch (ConditionException exception) {
			places.values().forEach(DeferredPlace::close);
			throw exception;
		}

		close();
		bound = new Bound(now, places);

		return places;
	}

	private DeferredPlace place(String id, Group group) {
		return conditions.deferredPlace("groups/" + id + ".requires", group.getRequires(), PermissionParts.ACTOR);
	}

	/**
	 * The groups the places were bound for, and their places by group id.
	 */
	private record Bound(Groups groups, Map<String, DeferredPlace> places) {
	}
}
