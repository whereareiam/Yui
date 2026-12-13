package me.whereareiam.yui.feeds.source.modrinth;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.feeds.api.FeedPublisher;
import me.whereareiam.yui.feeds.source.NewItems;
import me.whereareiam.yui.feeds.source.modrinth.entity.SeenVersionEntity;
import me.whereareiam.yui.feeds.source.modrinth.model.ModrinthProject;
import me.whereareiam.yui.feeds.source.modrinth.model.ModrinthSettings;
import me.whereareiam.yui.feeds.source.modrinth.model.ModrinthVersion;
import me.whereareiam.yui.feeds.source.modrinth.repository.SeenVersionRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * Looks at the projects of {@code settings.yml} every {@code every}, from half a minute after the plugin starts, and
 * hands Feeds each version it has not seen, oldest first. The first look at a project only learns its versions. A
 * project Modrinth cannot answer is logged and looked at again next time.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ModrinthPoller implements Reloadable {
	private static final Duration FIRST = Duration.ofSeconds(30);

	private final AtomicReference<ScheduledJob> job = new AtomicReference<>();

	private final @NotNull ObjectProvider<ModrinthSettings> settings;
	private final @NotNull Scheduler scheduler;
	private final @NotNull ModrinthApi api;
	private final @NotNull SeenVersionRepository seen;
	private final @NotNull FeedPublisher feeds;

	/**
	 * Starts looking.
	 */
	public void start() {
		schedule();
	}

	@Override
	public void reload() {
		if (job.get() != null) schedule();
	}

	/**
	 * Looks at every project once.
	 */
	void poll() {
		for (String project : settings.getObject().getProjects()) {
			try {
				poll(project);
			} catch (IOException failure) {
				log.warn("[Feeds] Modrinth's project {} could not be looked at: {}", project, failure.getMessage());
			}
		}
	}

	private void poll(String name) throws IOException {
		ModrinthProject project = api.project(name);
		String id = Objects.requireNonNull(project.getId(), "Modrinth answers a project with its id");
		List<ModrinthVersion> versions = api.versions(id).stream().filter(version -> version.getId() != null).toList();
		Set<String> known = seen.findByProject(id).stream().map(SeenVersionEntity::getVersionId).collect(Collectors.toSet());

		NewItems.of(versions, ModrinthVersion::getId, known).reversed()
				.forEach(version -> feeds.publish(ModrinthReleases.of(project, version)));
		versions.stream()
				.filter(version -> !known.contains(version.getId()))
				.forEach(version -> seen.save(new SeenVersionEntity(id, Objects.requireNonNull(version.getId()))));
	}

	private void schedule() {
		Duration every = Duration.ofSeconds(settings.getObject().getEvery().getSeconds());
		ScheduledJob previous = job.getAndSet(scheduler.every("look at Modrinth's projects", FIRST, every, this::poll));
		if (previous != null) previous.cancel();
	}
}
