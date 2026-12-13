package me.whereareiam.yui.interests.condition;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.RoleBackedCondition;
import me.whereareiam.yui.interests.service.ItemPicks;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * {@code interests:picked: [development, yui]}: the actor picked one of the listed items, in a group shown to them. The
 * items' roles stand for it when every listed item has one.
 */
@Component
@RequiredArgsConstructor
public final class PickedCondition implements ConditionType.Single<Actor, PickedCondition.Settings>,
		RoleBackedCondition<PickedCondition.Settings> {
	private final ItemPicks picks;

	/**
	 * The items, any of which holds.
	 */
	@Getter
	public static final class Settings {
		private final @NotNull List<String> items;

		@JsonCreator
		public Settings(@JsonProperty("items") @NotNull List<String> items) {
			this.items = List.copyOf(items);
		}
	}

	@Override
	public @NotNull String name() {
		return "picked";
	}

	@Override
	public @NotNull Class<Actor> subject() {
		return Actor.class;
	}

	@Override
	public @NotNull Class<Settings> settings() {
		return Settings.class;
	}

	@Override
	public @NotNull Outcome holds(@NotNull Actor subject, @NotNull Settings settings) {
		Set<String> picked = picks.active(subject.getUser().getIdLong());

		return Outcome.when(settings.getItems().stream().anyMatch(picked::contains));
	}

	@Override
	public @NotNull Optional<List<RoleRef>> roles(@NotNull Settings settings) {
		return RoleBackedCondition.all(settings.getItems(), picks::role);
	}
}
