package me.whereareiam.yui.feeds.source.modrinth;

import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.source.modrinth.entity.SeenVersionEntity;
import me.whereareiam.yui.feeds.source.modrinth.model.ModrinthProject;
import me.whereareiam.yui.feeds.source.modrinth.model.ModrinthSettings;
import me.whereareiam.yui.feeds.source.modrinth.model.ModrinthVersion;
import me.whereareiam.yui.feeds.source.modrinth.repository.SeenVersionRepository;
import me.whereareiam.yui.feeds.source.modrinth.type.ModrinthVersionType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.io.IOException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Looks at Modrinth's projects and hands Feeds the versions it has not seen.
 */
class ModrinthPollerTest {
	private static final ModrinthProject YUI = ModrinthProject.builder().id("AbCdEfGh").slug("yui").title("Yui").build();

	private final Modrinth api = new Modrinth();
	private final List<FeedEvent> published = new ArrayList<>();
	private final ModrinthPoller poller = new ModrinthPoller(settings(), new ManualScheduler(Clock.systemUTC()), api, new Seen(),
			published::add);

	@Test
	void theFirstLook_PostsNothing_AndALaterOne_TheNewVersionsOldestFirst() {
		api.versions = List.of(version("1", ModrinthVersionType.RELEASE));
		poller.poll();
		assertTrue(published.isEmpty());

		api.versions = List.of(version("3", ModrinthVersionType.BETA), version("2", ModrinthVersionType.RELEASE),
				version("1", ModrinthVersionType.RELEASE));
		poller.poll();
		poller.poll();

		assertEquals(List.of("2", "3"), published.stream().map(FeedEvent::getReference).toList());
		assertEquals(List.of(EventAction.PUBLISHED, EventAction.PRERELEASED), published.stream().map(FeedEvent::getAction).toList());
		assertEquals("https://modrinth.com/project/yui/version/v3", published.get(1).getUrl());
	}

	@Test
	void aProjectModrinthDoesNotAnswer_IsLookedAtNextTime() {
		api.answers = false;
		poller.poll();
		api.answers = true;
		api.versions = List.of(version("1", ModrinthVersionType.RELEASE));
		poller.poll();

		assertTrue(published.isEmpty());
	}

	private static ModrinthVersion version(String number, ModrinthVersionType type) {
		return ModrinthVersion.builder().id("v" + number).versionNumber(number).name(number).versionType(type).build();
	}

	@SuppressWarnings("unchecked")
	private static ObjectProvider<ModrinthSettings> settings() {
		ObjectProvider<ModrinthSettings> settings = mock(ObjectProvider.class);
		when(settings.getObject()).thenReturn(new ModrinthSettings(List.of("yui"), null));

		return settings;
	}

	/**
	 * Modrinth knowing the project {@code yui}, with the versions a test gives it, newest first.
	 */
	private static final class Modrinth extends ModrinthApi {
		private List<ModrinthVersion> versions = List.of();
		private boolean answers = true;

		private Modrinth() {
			super(new ManualScheduler(Clock.systemUTC()));
		}

		@Override
		public ModrinthProject project(String project) throws IOException {
			if (!answers) throw new IOException("Modrinth answered 503");

			return YUI;
		}

		@Override
		public List<ModrinthVersion> versions(String project) {
			return versions;
		}
	}

	/**
	 * The versions seen, in memory.
	 */
	private static final class Seen extends InMemoryRepository<SeenVersionEntity, String> implements SeenVersionRepository {
		private Seen() {
			super(SeenVersionEntity::getId);
		}

		@Override
		public List<SeenVersionEntity> findByProject(String project) {
			return findAll(seen -> project.equals(seen.getProject()));
		}
	}
}
