package me.whereareiam.yui.api.event;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

/**
 * A fact about a member changed: the languages they speak, that they are verified, what they picked or own. The owner of
 * the fact publishes it once the change is stored, whether or not the fact has a role, so whatever depends on the
 * member's facts (who may see a channel) is checked again.
 *
 * <pre>{@code
 * members.save(new VerifiedMemberEntity(member, clock.instant()));
 * events.publishEvent(new FactChangedEvent(member, "onboarding:verified"));
 * }</pre>
 */
@Value
public class FactChangedEvent {
	/**
	 * The member's user id.
	 */
	long member;

	/**
	 * What changed, for the log, named as its condition is: {@code language}, {@code onboarding:verified}.
	 */
	@NotNull String fact;
}
