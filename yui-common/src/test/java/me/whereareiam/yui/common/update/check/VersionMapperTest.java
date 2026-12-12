package me.whereareiam.yui.common.update.check;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VersionMapperTest {
	@Test
	void kindOf_TellsReleasesPreReleasesAndOtherVersionsApart() {
		assertEquals(VersionKind.RELEASE, VersionMapper.kindOf("1.2.3"));
		assertEquals(VersionKind.RELEASE, VersionMapper.kindOf("v2.0.0"));
		assertEquals(VersionKind.PRE_RELEASE, VersionMapper.kindOf("0.0.1-dev.386+2ece0ca"));
		assertEquals(VersionKind.PRE_RELEASE, VersionMapper.kindOf("2.0.0-rc.1"));
		assertEquals(VersionKind.UNVERSIONED, VersionMapper.kindOf("dev-ffdb76d"));
	}
}
