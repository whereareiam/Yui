package me.whereareiam.yui.onboarding.permission;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.AnyOfCondition;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * {@code onboarding:verified: true}: the actor finished onboarding; {@code onboarding:verified: false}, they did not.
 */
@Component
@RequiredArgsConstructor
public final class VerifiedCondition implements ConditionType.Single<Actor, VerifiedCondition.Settings>,
		AnyOfCondition<VerifiedCondition.Settings> {
	private final OnboardingService onboarding;

	/**
	 * How the condition is written: {@code onboarding:verified: true} asks for a verified actor, {@code onboarding:verified: false} for one
	 * who is not.
	 */
	@Getter
	public static final class Settings {
		private final boolean verified;

		@JsonCreator
		public Settings(@JsonProperty("verified") boolean verified) {
			this.verified = verified;
		}
	}

	@Override
	public @NotNull String name() {
		return "verified";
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
		return Outcome.when(onboarding.isVerified(subject.getUser().getIdLong()) == settings.isVerified());
	}

	@Override
	public @NotNull Set<Boolean> values(@NotNull Settings settings) {
		return Set.of(settings.isVerified());
	}
}
