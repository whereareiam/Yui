package me.whereareiam.yui.common.permission.type.member;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.permission.Actor;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code user: "123..."}: the actor is one of the listed users, by id.
 */
@Component
public final class UserCondition implements ConditionType.Single<Actor, UserCondition.Settings> {
	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * The ids of the users the actor is one of.
		 */
		private final @NotNull List<String> users;

		@JsonCreator
		private Settings(@JsonProperty("users") @NotNull List<String> users) {
			this.users = users;
		}
	}

	@Override
	public @NotNull String name() {
		return "user";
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
		return Outcome.when(settings.getUsers().contains(subject.getUser().getId()));
	}
}
