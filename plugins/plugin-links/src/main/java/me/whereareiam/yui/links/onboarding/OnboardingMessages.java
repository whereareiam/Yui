package me.whereareiam.yui.links.onboarding;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code onboarding} of {@code messages/<locale>.yml}: the check button shown beside an invitation page, and its answers.
 */
@Messages("links.onboarding")
public interface OnboardingMessages {
	/**
	 * The button that asks the source right away whether the account is linked.
	 */
	@Default("Check")
	@NotNull Message check();

	/**
	 * The member pressed {@link #check()} before the source knew of their account.
	 */
	@Default("Your account isn't connected yet. Connect it on the website and try again.")
	@NotNull Message notLinkedYet();

	/**
	 * The source could not be asked right now.
	 */
	@Default("Your account couldn't be checked right now. Try again in a minute.")
	@NotNull Message unavailable();
}
