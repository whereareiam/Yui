package me.whereareiam.yui.common.update.check;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReleaseCheckTest {
	@Test
	void testBothPureSemver_validCombinations() {
		// Both pure semver
		assertTrue(ReleaseCheck.bothPureSemver("1.0.0", "1.0.1"));
		assertTrue(ReleaseCheck.bothPureSemver("2.5.3", "2.5.4"));
		assertTrue(ReleaseCheck.bothPureSemver("10.20.30", "10.20.31"));
	}

	@Test
	void testBothPureSemver_invalidCombinations() {
		// One has suffix
		assertFalse(ReleaseCheck.bothPureSemver("1.0.0-RC1", "1.0.0"));
		assertFalse(ReleaseCheck.bothPureSemver("1.0.0", "1.0.0-SNAPSHOT"));
		assertFalse(ReleaseCheck.bothPureSemver("1.0.0-alpha", "1.0.0-beta"));

		// Invalid formats
		assertFalse(ReleaseCheck.bothPureSemver("1.0", "1.0.0"));
		assertFalse(ReleaseCheck.bothPureSemver("dev", "1.0.0"));
	}

	@Test
	void testCompareSemver_equality() {
		assertEquals(0, ReleaseCheck.compareSemver("1.0.0", "1.0.0"));
		assertEquals(0, ReleaseCheck.compareSemver("2.5.10", "2.5.10"));
		assertEquals(0, ReleaseCheck.compareSemver("10.20.30", "10.20.30"));
	}

	@Test
	void testCompareSemver_majorVersionDifference() {
		// 2.0.0 > 1.0.0
		assertTrue(ReleaseCheck.compareSemver("2.0.0", "1.0.0") > 0);
		assertTrue(ReleaseCheck.compareSemver("1.0.0", "2.0.0") < 0);

		// 10.0.0 > 9.0.0
		assertTrue(ReleaseCheck.compareSemver("10.0.0", "9.0.0") > 0);
	}

	@Test
	void testCompareSemver_minorVersionDifference() {
		// 1.1.0 > 1.0.0
		assertTrue(ReleaseCheck.compareSemver("1.1.0", "1.0.0") > 0);
		assertTrue(ReleaseCheck.compareSemver("1.0.0", "1.1.0") < 0);

		// 1.10.0 > 1.9.0 (numeric comparison, not lexicographic)
		assertTrue(ReleaseCheck.compareSemver("1.10.0", "1.9.0") > 0);
	}

	@Test
	void testCompareSemver_patchVersionDifference() {
		// 1.0.1 > 1.0.0
		assertTrue(ReleaseCheck.compareSemver("1.0.1", "1.0.0") > 0);
		assertTrue(ReleaseCheck.compareSemver("1.0.0", "1.0.1") < 0);

		// 1.0.10 > 1.0.9 (numeric comparison)
		assertTrue(ReleaseCheck.compareSemver("1.0.10", "1.0.9") > 0);
	}

	@Test
	void testCompareSemver_complexScenarios() {
		// Major version takes precedence
		assertTrue(ReleaseCheck.compareSemver("2.0.0", "1.99.99") > 0);

		// Minor version takes precedence over patch
		assertTrue(ReleaseCheck.compareSemver("1.1.0", "1.0.99") > 0);

		// Real-world scenarios
		assertTrue(ReleaseCheck.compareSemver("1.2.3", "1.2.2") > 0);
		assertTrue(ReleaseCheck.compareSemver("2.0.0", "1.9.9") > 0);
		assertTrue(ReleaseCheck.compareSemver("1.10.0", "1.9.0") > 0);
	}
}
