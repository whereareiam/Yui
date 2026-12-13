package me.whereareiam.yui.api.permission;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.conditia.model.Part;

/**
 * The parts Yui's places supply to Conditia: the {@code actor}, the member who acts, and the {@code location}, where
 * they act, for a command, a button or a message alike. A condition type names the part it is about by type, so
 * a plugin's {@code ConditionType.Single<Actor, Settings>} is asked of the actor.
 *
 * <pre>{@code
 * conditions.scope("onboarding").register(new VerifiedCondition(accounts)); // onboarding:verified: true, about the actor
 * }</pre>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PermissionParts {
	public static final Part<Actor> ACTOR = Part.of("actor", Actor.class);
	public static final Part<Location> LOCATION = Part.of("location", Location.class);
}
