package me.whereareiam.yui.api.annotation.journey;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a bean implementing {@link me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition} as a step of
 * a journey, found when Yui or a plugin starts. Steps run in their order, unless the journey's configuration places them
 * itself, inside the {@link JourneyGroup} they name, if any; a bean marked so that does not implement the definition
 * stops the start.
 *
 * <pre>{@code
 * @JourneyStep(journeyId = "onboarding", stepId = "welcome", order = 10)
 * public class WelcomeStep implements JourneyStepDefinition<OnboardingState> { ... }
 * }</pre>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface JourneyStep {
	String journeyId();

	String stepId();

	int order() default 0;

	String groupId() default "";
}
