package me.whereareiam.yui.feeds.source.forgejo;

import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.source.ReleaseHistory;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Optional;

/**
 * The release history of repositories at a Forgejo instance, from its API, found beside the repository's own address
 * ({@code https://forge.example/owner/name} lists at {@code https://forge.example/api/v1/repos/owner/name/releases}).
 */
@Component
public class ForgejoReleases extends ReleaseHistory {
	public ForgejoReleases(@NotNull Scheduler scheduler) {
		super(scheduler, ForgejoFeed.ID, ForgejoReleases::releases);
	}

	/**
	 * @param project a repository at a Forgejo instance
	 * @return where the instance lists its releases, or empty when its address does not end with its name
	 */
	static @NotNull Optional<URI> releases(@NotNull FeedProject project) {
		String suffix = "/" + project.getName();
		if (!project.getUrl().endsWith(suffix)) return Optional.empty();

		String instance = project.getUrl().substring(0, project.getUrl().length() - suffix.length());

		return Optional.of(URI.create(instance + "/api/v1/repos/" + project.getName() + "/releases?limit=30"));
	}
}
