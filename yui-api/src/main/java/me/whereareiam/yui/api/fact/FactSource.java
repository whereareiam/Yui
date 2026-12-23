package me.whereareiam.yui.api.fact;

import org.jetbrains.annotations.NotNull;

/**
 * The owner of a fact about members, such as the languages they speak (Yui), that they are verified (Onboarding) or
 * the items they picked (Interests). It keeps the fact in its own table and says when it {@link Facts#changed changed};
 * a condition of the same name reads it. Yui does the rest: it gives and takes the roles whose {@code when} names the
 * condition, also for a joining member, and on {@code /clear} has every source forget the member.
 *
 * <p>A bean of this type is found in Yui's context and in each plugin's, and goes with its plugin.</p>
 *
 * <pre>{@code
 * @Component
 * public class VerifiedMembers implements FactSource {
 *     public String fact() {
 *         return "onboarding:verified";
 *     }
 *
 *     public void forget(long member) {
 *         members.deleteById(member);
 *     }
 * }
 * }</pre>
 */
public interface FactSource {
	/**
	 * @return the fact, named as its condition is, a plugin's with its id: {@code language}, {@code onboarding:verified}
	 */
	@NotNull String fact();

	/**
	 * Forgets the fact for the member, whose profile was cleared. Yui announces the change after.
	 *
	 * @param member the member's user id
	 */
	void forget(long member);
}
