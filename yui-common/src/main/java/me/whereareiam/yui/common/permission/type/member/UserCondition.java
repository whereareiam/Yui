package me.whereareiam.yui.common.permission.type.member;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.UserRef;
import me.whereareiam.yui.api.permission.Actor;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code user: owner}: the actor is one of the listed users, each an Atlas name or an id.
 */
@Component
@RequiredArgsConstructor
public final class UserCondition implements ConditionType.Single<Actor, UserCondition.Settings> {
	private final @NotNull Atlas atlas;

	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * The users the actor is one of.
		 */
		private final @NotNull List<UserRef> users;

		@JsonCreator
		private Settings(@JsonProperty("users") @NotNull List<UserRef> users) {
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
		long user = subject.getUser().getIdLong();

		return Outcome.when(settings.getUsers().stream().anyMatch(listed -> atlas.ids(listed).contains(user)));
	}
}
