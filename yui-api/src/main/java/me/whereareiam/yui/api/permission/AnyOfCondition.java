package me.whereareiam.yui.api.permission;

import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * A condition type that holds when any of the values it lists does, such as {@code language: [de, ru]}. Yui then knows
 * which roles of {@code roles/} say the same: those whose {@code when} is such a condition about some of the values.
 * Discord lets members in by role, any one role being enough, so where an access entry of a kept channel names only a
 * condition whose every value has a role, Authority writes one overwrite per role instead of one per member.
 *
 * <p>A condition type implements it beside its {@link me.whereareiam.conditia.ConditionType} shape, with the same
 * settings. One without a list has a single value, such as whether the member is verified.</p>
 *
 * <pre>{@code
 * public final class PickedCondition implements ConditionType.Single<Actor, Settings>, AnyOfCondition<Settings> {
 *     public Set<String> values(Settings settings) {
 *         return Set.copyOf(settings.getItems());
 *     }
 * }
 * }</pre>
 *
 * @param <S> the settings a condition of the type is written with
 */
public interface AnyOfCondition<S> {
	/**
	 * @return the class a condition's settings are read into, the condition type's own
	 */
	@NotNull Class<S> settings();

	/**
	 * @param settings the condition's settings
	 * @return the values the condition lists, any of which holds; compared by {@code equals}
	 */
	@NotNull Set<?> values(@NotNull S settings);
}
