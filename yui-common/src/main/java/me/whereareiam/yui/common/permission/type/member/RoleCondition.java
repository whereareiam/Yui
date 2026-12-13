package me.whereareiam.yui.common.permission.type.member;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.RoleBackedCondition;
import net.dv8tion.jda.api.entities.Role;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * {@code role: staff}: the actor holds every listed role, each an Atlas name or an id; a name that stands for several
 * roles holds with any of them. A condition of one role is its own role's to stand for; several roles must all be held,
 * which no single role stands for.
 */
@Component
@RequiredArgsConstructor
public final class RoleCondition implements ConditionType.Single<Actor, RoleCondition.Settings>,
		RoleBackedCondition<RoleCondition.Settings> {
	private final @NotNull Atlas atlas;

	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * The roles the actor holds.
		 */
		private final @NotNull List<RoleRef> roles;

		@JsonCreator
		private Settings(@JsonProperty("roles") @NotNull List<RoleRef> roles) {
			this.roles = roles;
		}
	}

	@Override
	public @NotNull String name() {
		return "role";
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
		return Outcome.when(subject.member()
				.map(member -> member.getRoles().stream().map(Role::getIdLong).collect(Collectors.toSet()))
				.map(held -> settings.getRoles().stream().allMatch(role -> atlas.ids(role).stream().anyMatch(held::contains)))
				.orElse(false));
	}

	@Override
	public @NotNull Optional<List<RoleRef>> roles(@NotNull Settings settings) {
		return settings.getRoles().size() == 1 ? Optional.of(settings.getRoles()) : Optional.empty();
	}
}
