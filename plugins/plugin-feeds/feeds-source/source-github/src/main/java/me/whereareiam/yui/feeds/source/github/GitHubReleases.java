package me.whereareiam.yui.feeds.source.github;

import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.feeds.source.ReleaseHistory;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Optional;

/**
 * The release history of repositories at GitHub, from its public API, which lets a client without a token ask 60 times
 * an hour; Feeds asks once for each release.
 */
@Component
public class GitHubReleases extends ReleaseHistory {
	private static final String REPOSITORIES = "https://api.github.com/repos/";

	public GitHubReleases(@NotNull Scheduler scheduler) {
		super(scheduler, GitHubFeed.ID, project -> Optional.of(URI.create(REPOSITORIES + project.getName() + "/releases?per_page=30")));
	}
}
