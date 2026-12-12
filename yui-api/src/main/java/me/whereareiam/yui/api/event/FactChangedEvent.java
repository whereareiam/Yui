package me.whereareiam.yui.api.event;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

/**
 * A fact about a member changed: the languages they speak, that they are verified, what they picked or own. Yui
 * publishes it when the owner of the fact says so through {@link me.whereareiam.yui.api.fact.Facts#changed} and when a
 * cleared profile forgets the fact, whether or not the fact has a role, so whatever depends on the member's facts (who
 * may see a channel) is checked again.
 *
 * <pre>{@code
 * @TransactionalEventListener(fallbackExecution = true)
 * public void onFactChanged(FactChangedEvent event) {
 *     check(event.getMember());
 * }
 * }</pre>
 */
@Value
public class FactChangedEvent {
	/**
	 * The member's user id.
	 */
	long member;

	/**
	 * What changed, named as its condition is: {@code language}, {@code onboarding:verified}.
	 */
	@NotNull String fact;
}
