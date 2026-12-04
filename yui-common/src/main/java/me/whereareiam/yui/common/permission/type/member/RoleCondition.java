package me.whereareiam.yui.common.permission.type.member;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.permission.Actor;
import net.dv8tion.jda.api.entities.Role;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code role: "123..."}: the actor holds every listed role, by id.
 */
@Component
public final class RoleCondition implements ConditionType.Single<Actor, RoleCondition.Settings> {
	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * The ids of the roles the actor holds.
		 */
		private final @NotNull List<String> roles;

		@JsonCreator
		private Settings(@JsonProperty("roles") @NotNull List<String> roles) {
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
				.map(member -> member.getRoles().stream().map(Role::getId).toList().containsAll(settings.getRoles()))
				.orElse(false));
	}
}
