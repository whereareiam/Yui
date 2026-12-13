package me.whereareiam.yui.api.permission;

import me.whereareiam.yui.api.atlas.ref.RoleRef;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * A condition type that roles stand for: a member passes one of its conditions when they hold any of the roles it
 * answers. Discord lets members in by role, any one role being enough, so where an access entry of a kept channel
 * names only such a condition, Authority writes one overwrite per role instead of one per member. A condition about a
 * fact names the roles its source gives for the values it lists, {@code role:} the role it names.
 *
 * <p>A condition type implements it beside its {@link me.whereareiam.conditia.ConditionType} shape, with the same
 * settings.</p>
 *
 * <pre>{@code
 * public final class VerifiedCondition implements ConditionType.Single<Actor, Settings>, RoleBackedCondition<Settings> {
 *     public Optional<List<RoleRef>> roles(Settings settings) {
 *         return settings.isVerified() ? members.role().map(List::of) : Optional.empty();
 *     }
 * }
 * }</pre>
 *
 * @param <S> the settings a condition of the type is written with
 */
public interface RoleBackedCondition<S> {
	/**
	 * @return the class a condition's settings are read into, the condition type's own
	 */
	@NotNull Class<S> settings();

	/**
	 * The roles that stand for a condition: a member who holds any of them passes it.
	 *
	 * @param settings the condition's settings
	 * @return the roles, empty when roles cannot stand for the condition, such as when a value it lists has no role or
	 * it asks for a fact to be missing
	 */
	@NotNull Optional<List<RoleRef>> roles(@NotNull S settings);

	/**
	 * The roles of a condition that lists values, any of which holds, such as languages: the role of each value.
	 *
	 * @param values the values the condition lists
	 * @param role   the role of a value, empty when it has none
	 * @param <V>    the values' type
	 * @return the roles, empty when the condition lists no value or a value has no role
	 */
	static <V> @NotNull Optional<List<RoleRef>> all(@NotNull Collection<V> values, @NotNull Function<V, Optional<RoleRef>> role) {
		List<RoleRef> roles = new ArrayList<>();
		for (V value : values) {
			Optional<RoleRef> found = role.apply(value);
			if (found.isEmpty()) return Optional.empty();

			roles.add(found.get());
		}

		return roles.isEmpty() ? Optional.empty() : Optional.of(List.copyOf(roles));
	}
}
