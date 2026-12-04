package me.whereareiam.yui.api.annotation.journey;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a bean implementing {@link me.whereareiam.yui.api.journey.definition.group.JourneyGroupDefinition} as a group
 * of steps of a journey, found when Yui or a plugin starts. Steps join the group by naming its id in
 * {@link JourneyStep#groupId()}; groups run in their order within the journey.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface JourneyGroup {
	String journeyId();

	String groupId();

	int order() default 0;
}
