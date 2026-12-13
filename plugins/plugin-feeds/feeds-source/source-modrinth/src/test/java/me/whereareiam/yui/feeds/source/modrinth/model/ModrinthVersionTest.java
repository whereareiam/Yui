package me.whereareiam.yui.feeds.source.modrinth.model;

import me.whereareiam.yui.feeds.source.FeedJson;
import me.whereareiam.yui.feeds.source.modrinth.type.ModrinthVersionType;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Reads the versions Modrinth answers.
 */
class ModrinthVersionTest {
	@Test
	void aVersion_IsReadWithItsNumberAndType_AnUnknownTypeAsOther() {
		ModrinthVersion[] versions = FeedJson.read("""
				[{"id": "IIJJKKLL", "name": "Yui 1.2", "version_number": "1.2.0", "version_type": "beta", "changelog": "Notes",
				"downloads": 5}, {"id": "AABBCCDD", "version_type": "nightly"}]
				""".getBytes(StandardCharsets.UTF_8), ModrinthVersion[].class).orElseThrow();

		assertEquals("1.2.0", versions[0].getVersionNumber());
		assertEquals(ModrinthVersionType.BETA, versions[0].getVersionType());
		assertEquals(ModrinthVersionType.OTHER, versions[1].getVersionType());
	}
}
