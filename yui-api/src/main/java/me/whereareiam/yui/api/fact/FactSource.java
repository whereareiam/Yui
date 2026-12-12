package me.whereareiam.yui.api.fact;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The owner of a fact about members, such as the languages they speak (Yui), that they are verified (Onboarding) or
 * the topics they picked (Interests). It keeps the fact in its own table and answers which roles a member holds for
 * it; Yui does the rest: it gives a joining member the roles of every source, makes the roles follow once the owner
 * says the fact {@link Facts#changed changed}, and on {@code /clear} has every source forget the member and takes
 * their roles.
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
 *     public List<FactRole> roles(long member) {
 *         return List.of(new FactRole(settings.getVerifiedRole(), isVerified(member), null));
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
	 * Every role that follows the fact, and whether the member holds it now. A role the member should not hold is
	 * listed as not held, so it is taken when the fact changes; a role the server owner did not set is left out.
	 *
	 * @param member the member's user id
	 * @return the roles of the fact, as the member should hold them
	 */
	@NotNull List<FactRole> roles(long member);

	/**
	 * Forgets the fact for the member, whose profile was cleared. Yui takes the roles and announces the change after.
	 *
	 * @param member the member's user id
	 */
	void forget(long member);
}
