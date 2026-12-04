package me.whereareiam.yui.onboarding.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/audit.yml}: the audit entries of onboarding, {@code onboarding.started} and the others.
 * {@code {mention}} is the member; {@code {initiator}} is who started it by hand, or {@code none}.
 */
@Messages("onboarding.audit")
public interface AuditMessages {
	Started started();

	Completed completed();

	Failed failed();

	Abandoned abandoned();

	Timeout timeout();

	/**
	 * The texts of one entry.
	 */
	interface Entry {
		Message title();

		Message description(String mention, String initiator);
	}

	interface Started extends Entry {
		@Override
		@Default("Onboarding started")
		Message title();

		@Override
		@Default("{initiator, select, none {{mention} began onboarding.} other {{initiator} started onboarding for {mention}.}}")
		Message description(String mention, String initiator);
	}

	interface Completed extends Entry {
		@Override
		@Default("Onboarding completed")
		Message title();

		@Override
		@Default("{mention} is verified.")
		Message description(String mention, String initiator);
	}

	interface Failed extends Entry {
		@Override
		@Default("Onboarding failed")
		Message title();

		@Override
		@Default("The onboarding of {mention} failed.")
		Message description(String mention, String initiator);
	}

	interface Abandoned extends Entry {
		@Override
		@Default("Onboarding abandoned")
		Message title();

		@Override
		@Default("{mention} left onboarding before finishing it.")
		Message description(String mention, String initiator);
	}

	interface Timeout extends Entry {
		@Override
		@Default("Onboarding timed out")
		Message title();

		@Override
		@Default("{mention} did not finish onboarding in time.")
		Message description(String mention, String initiator);
	}
}
