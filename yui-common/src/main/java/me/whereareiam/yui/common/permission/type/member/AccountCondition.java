package me.whereareiam.yui.common.permission.type.member;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.permission.Actor;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * {@code account: 30d}: the actor's Discord account is at least that old.
 */
@Component
public final class AccountCondition implements ConditionType.Single<Actor, AccountCondition.Settings> {
	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * How old the actor's account is at least.
		 */
		private final @NotNull Duration age;

		@JsonCreator
		private Settings(@JsonProperty("age") @NotNull Duration age) {
			this.age = age;
		}
	}

	@Override
	public @NotNull String name() {
		return "account";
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
		Instant oldEnough = subject.getUser().getTimeCreated().toInstant().plusSeconds(settings.getAge().getSeconds());

		return Outcome.when(oldEnough.isBefore(Instant.now()));
	}
}
