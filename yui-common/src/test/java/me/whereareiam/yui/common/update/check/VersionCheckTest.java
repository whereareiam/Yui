package me.whereareiam.yui.common.update.check;

import me.whereareiam.yui.api.event.update.UpdateAvailableEvent;
import me.whereareiam.yui.api.model.update.UpdateSource;
import me.whereareiam.yui.api.update.UpdateProvider;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VersionCheckTest {
	private static final UpdateSource AT = UpdateSource.builder().provider("published").id("yui").build();

	private final List<Object> events = new ArrayList<>();
	private final VersionCheck check = new VersionCheck(events::add);

	@Test
	void aNewerDevelopmentBuild_IsAnnouncedByItsVersion() {
		check.check(component("0.0.1-dev.386+2ece0ca"), published("1.0.0", "0.0.1-dev.390+6073e44"), AT, VersionKind.PRE_RELEASE, false);

		UpdateAvailableEvent event = (UpdateAvailableEvent) events.getFirst();
		assertEquals("0.0.1-dev.390+6073e44", event.getLatestVersion());
		assertTrue(event.isDevBuild());
	}

	@Test
	void theSameOrAnOlderBuild_IsNotAnnounced() {
		check.check(component("0.0.1-dev.386+2ece0ca"), published("1.0.0", "0.0.1-dev.386+0000000"), AT, VersionKind.PRE_RELEASE, false);
		check.check(component("1.2.0"), published("1.1.9", "1.2.1-dev.1+abc1234"), AT, VersionKind.RELEASE, false);

		assertEquals(List.of(), events);
	}

	@Test
	void aNewerRelease_IsAnnouncedForARelease() {
		check.check(component("1.2.0"), published("v1.10.0", "2.0.0-dev.1+abc1234"), AT, VersionKind.RELEASE, false);

		assertEquals("1.10.0", ((UpdateAvailableEvent) events.getFirst()).getLatestVersion());
	}

	private static CheckedComponent component(String version) {
		return new CheckedComponent("yui", "Yui", version);
	}

	private static UpdateProvider published(String release, String preRelease) {
		return new UpdateProvider() {
			@Override
			public @NotNull String getId() {
				return "published";
			}

			@Override
			public @NotNull Optional<String> fetchLatest(@NotNull UpdateSource source) {
				return Optional.of(release);
			}

			@Override
			public @NotNull Optional<String> fetchLatestPreRelease(@NotNull UpdateSource source) {
				return Optional.of(preRelease);
			}
		};
	}
}
