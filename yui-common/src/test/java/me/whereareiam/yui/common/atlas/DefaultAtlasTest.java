package me.whereareiam.yui.common.atlas;

import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.exception.AtlasException;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.atlas.file.AtlasIndex;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Looking names up: ids stand for themselves, a name gives its ids of the asked kind, written singular or plural.
 */
class DefaultAtlasTest {
	private final DefaultAtlas atlas = new DefaultAtlas(new FixedAtlasFiles(new AtlasIndex(Map.of(
			"socialismus", new AtlasIndex.Entry("software.yml", Map.of("role", Set.of(1L), "category", Set.of(2L))),
			"staff", new AtlasIndex.Entry("staff.yml", Map.of("roles", Set.of(3L, 4L)))
	))), new AtlasKinds(), List.of());

	@Test
	void anId_StandsForItself() {
		assertEquals(Set.of(42L), atlas.ids(RoleRef.of("42")));
	}

	@Test
	void aName_GivesItsIdsOfTheKind() {
		assertEquals(Set.of(1L), atlas.ids(RoleRef.of("socialismus")));
		assertEquals(2L, atlas.id(CategoryRef.of("socialismus")));
		assertEquals(Set.of(3L, 4L), atlas.ids(RoleRef.of("staff")));
	}

	@Test
	void aNameWithoutTheKind_SaysWhatItHas() {
		AtlasException failure = assertThrows(AtlasException.class, () -> atlas.ids(ChannelRef.of("socialismus")));

		assertTrue(failure.getMessage().contains("names no channel") && failure.getMessage().contains("role"), failure.getMessage());
	}

	@Test
	void anUnknownName_IsRefused() {
		assertThrows(AtlasException.class, () -> atlas.ids(RoleRef.of("moderators")));
	}

	@Test
	void oneId_IsRefusedForAName_OfSeveral() {
		assertThrows(AtlasException.class, () -> atlas.id(RoleRef.of("staff")));
	}

	@Test
	void names_AreThoseWithTheKind() {
		assertEquals(Map.of("socialismus", Set.of(1L), "staff", Set.of(3L, 4L)), atlas.names(DiscordKind.ROLE));
		assertEquals(Map.of("socialismus", Set.of(2L)), atlas.names(DiscordKind.CATEGORY));
	}
}
