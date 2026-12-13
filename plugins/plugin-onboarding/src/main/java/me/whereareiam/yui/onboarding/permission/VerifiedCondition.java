package me.whereareiam.yui.onboarding.permission;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.RoleBackedCondition;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import me.whereareiam.yui.onboarding.service.VerifiedMembers;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * {@code onboarding:verified: true}: the actor finished onboarding; {@code onboarding:verified: false}, they did not.
 * The verified role stands for {@code true}, when {@code onboarding.yml} sets one.
 */
@Component
@RequiredArgsConstructor
public final class VerifiedCondition implements ConditionType.Single<Actor, VerifiedCondition.Settings>,
		RoleBackedCondition<VerifiedCondition.Settings> {
	private final OnboardingService onboarding;
	private final VerifiedMembers members;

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
	public @NotNull Optional<List<RoleRef>> roles(@NotNull Settings settings) {
		return settings.isVerified() ? members.role().map(List::of) : Optional.empty();
	}
}
