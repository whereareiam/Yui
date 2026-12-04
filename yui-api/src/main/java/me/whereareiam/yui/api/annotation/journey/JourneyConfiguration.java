package me.whereareiam.yui.api.annotation.journey;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a bean as the configuration of a journey, found when Yui or a plugin starts. The bean may implement
 * {@link me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition}; a session store named here takes
 * precedence over the one it returns. The steps of the journey are the beans marked {@link JourneyStep} with the
 * same journey id.
 *
 * <pre>{@code
 * @JourneyConfiguration(journeyId = "onboarding")
 * public class OnboardingJourneys implements JourneyConfigurationDefinition { ... }
 * }</pre>
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface JourneyConfiguration {
	String journeyId();

	String sessionStore() default "";
}
