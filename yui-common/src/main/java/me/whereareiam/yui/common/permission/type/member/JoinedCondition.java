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
 * {@code joined: 7d}: the actor joined Yui's guild at least that long ago.
 */
@Component
public final class JoinedCondition implements ConditionType.Single<Actor, JoinedCondition.Settings> {
	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * How long ago the actor joined at least.
		 */
		private final @NotNull Duration ago;

		@JsonCreator
		private Settings(@JsonProperty("ago") @NotNull Duration ago) {
			this.ago = ago;
		}
	}

	@Override
	public @NotNull String name() {
		return "joined";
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
				.map(member -> member.getTimeJoined().toInstant().plusSeconds(settings.getAgo().getSeconds()).isBefore(Instant.now()))
				.orElse(false));
	}
}
