package me.whereareiam.yui.feeds.source;

import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.feeds.api.FeedPublisher;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import me.whereareiam.yui.feeds.source.model.ListedRelease;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Hands Feeds a release of a public repository with the release before it, which a webhook does not tell: it asks the
 * service's API for the repository's releases, without a token, on the source's scheduler, and completes the event with
 * the previous release and the comparison of the two tags. GitHub and Forgejo list releases alike, newest first. When
 * the service cannot be asked, the release is handed on without them, and why is logged. Every other event is handed on
 * as it is, at once.
 */
@Slf4j
public class ReleaseHistory {
	private final @NotNull Scheduler scheduler;
	private final @NotNull FeedFetcher fetcher;
	private final @NotNull Function<FeedProject, Optional<URI>> releases;

	/**
	 * @param scheduler the source's scheduler
	 * @param source    the source's name, such as {@code feeds-github}
	 * @param releases  where the service lists a project's releases, newest first; empty for a project it cannot list
	 */
	public ReleaseHistory(
			@NotNull Scheduler scheduler,
			@NotNull String source,
			@NotNull Function<FeedProject, Optional<URI>> releases
	) {
		this.scheduler = scheduler;
		this.fetcher = new FeedFetcher(scheduler, source);
		this.releases = releases;
	}

	/**
	 * @param event an event of the source
	 * @param feeds where it is handed
	 */
	public void publish(@NotNull FeedEvent event, @NotNull FeedPublisher feeds) {
		String tag = event.getReference();
		Optional<URI> list = event.getKind() == EventKind.RELEASE && tag != null
				&& event.getProject().getVisibility() == Visibility.PUBLIC ? releases.apply(event.getProject()) : Optional.empty();
		if (list.isEmpty()) {
			feeds.publish(event);
			return;
		}

		scheduler.run("find the release before " + tag + " of " + event.getProject().getName(),
				() -> feeds.publish(complete(event, tag, list.get())));
	}

	private FeedEvent complete(FeedEvent release, String tag, URI list) {
		List<ListedRelease> listed;
		try {
			listed = FeedJson.read(fetcher.fetch(list), ListedRelease[].class)
					.map(List::of)
					.orElseThrow(() -> new IOException(list + " answered no list of releases"));
		} catch (IOException unreachable) {
			log.warn("[Feeds] The release before {} of {} is not known, so its post links no changes: {}", tag,
					release.getProject().getName(), unreachable.getMessage());
			return release;
		}

		return previous(listed, tag, release.getAction() == EventAction.PRERELEASED)
				.map(previous -> release.toBuilder()
						.previous(previous)
						.changes(release.getProject().getUrl() + "/compare/" + previous + "..." + tag)
						.build())
				.orElse(release);
	}

	/**
	 * @param releases   a repository's releases, newest first
	 * @param tag        a release's tag
	 * @param prerelease whether that release is a pre-release
	 * @return the tag of the release before it that is no draft, and no pre-release unless it is one itself; empty when
	 * there is none, or the list does not hold the release
	 */
	static @NotNull Optional<String> previous(@NotNull List<ListedRelease> releases, @NotNull String tag, boolean prerelease) {
		int index = 0;
		while (index < releases.size() && !tag.equals(releases.get(index).getTagName())) index++;

		return releases.stream()
				.skip(index + 1L)
				.filter(release -> !release.isDraft() && release.getTagName() != null && (prerelease || !release.isPrerelease()))
				.map(ListedRelease::getTagName)
				.findFirst();
	}
}
