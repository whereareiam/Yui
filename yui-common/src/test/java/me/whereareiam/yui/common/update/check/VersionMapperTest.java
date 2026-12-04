package me.whereareiam.yui.common.update.check;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VersionMapperTest {
	@Test
	void testIsReleaseVersion_validVersions() {
		// Valid release versions
		assertTrue(VersionMapper.isReleaseVersion("1.0.0"));
		assertTrue(VersionMapper.isReleaseVersion("1.2.3"));
		assertTrue(VersionMapper.isReleaseVersion("10.20.30"));
		assertTrue(VersionMapper.isReleaseVersion("1.0.0-RC1"));
		assertTrue(VersionMapper.isReleaseVersion("1.2.3-SNAPSHOT"));
		assertTrue(VersionMapper.isReleaseVersion("2.0.0-beta.1"));
	}

	@Test
	void testIsReleaseVersion_invalidVersions() {
		// Invalid versions
		assertFalse(VersionMapper.isReleaseVersion("dev"));
		assertFalse(VersionMapper.isReleaseVersion("DEV"));
		assertFalse(VersionMapper.isReleaseVersion("main-abc123"));
		assertFalse(VersionMapper.isReleaseVersion("feature-branch"));
		assertFalse(VersionMapper.isReleaseVersion("1.0"));
		assertFalse(VersionMapper.isReleaseVersion("1"));
		assertFalse(VersionMapper.isReleaseVersion("abc"));
	}

	@Test
	void kindOf_TellsLocalBranchAndReleaseBuildsApart() {
		assertEquals(VersionKind.LOCAL, VersionMapper.kindOf("dev"));
		assertEquals(VersionKind.LOCAL, VersionMapper.kindOf("DEV"));
		assertEquals(VersionKind.BRANCH, VersionMapper.kindOf("main-abc123"));
		assertEquals(VersionKind.RELEASE, VersionMapper.kindOf("1.2.3"));
		assertEquals(VersionKind.RELEASE, VersionMapper.kindOf("1.2.3-RC1"));
	}
}
