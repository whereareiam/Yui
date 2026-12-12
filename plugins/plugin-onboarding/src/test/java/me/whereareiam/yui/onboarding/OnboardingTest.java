package me.whereareiam.yui.onboarding;

import me.whereareiam.yui.api.persistence.MigrationLayout;
import org.junit.jupiter.api.Test;

import java.util.Set;

class OnboardingTest {
	@Test
	void migrations_AreWrittenOnce() {
		MigrationLayout.check("db/migration/" + Onboarding.ID + "/", Set.of("1", "2"));
	}
}
