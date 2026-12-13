package me.whereareiam.yui.feeds.source.modrinth;

import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.feeds.source.FeedFetcher;
import me.whereareiam.yui.feeds.source.FeedJson;
import me.whereareiam.yui.feeds.source.modrinth.model.ModrinthProject;
import me.whereareiam.yui.feeds.source.modrinth.model.ModrinthVersion;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Modrinth's public API: a project and its versions, without a token.
 */
@Component
public class ModrinthApi {
	private static final String PROJECTS = "https://api.modrinth.com/v2/project/";

	private final @NotNull FeedFetcher fetcher;

	public ModrinthApi(@NotNull Scheduler scheduler) {
		this.fetcher = new FeedFetcher(scheduler, ModrinthFeed.ID);
	}

	/**
	 * @param project a project's slug or id
	 * @return the project
	 * @throws IOException when Modrinth cannot be reached, knows no such project, or answers with something else
	 */
	public @NotNull ModrinthProject project(@NotNull String project) throws IOException {
		return FeedJson.read(fetcher.fetch(uri(project, "")), ModrinthProject.class)
				.orElseThrow(() -> new IOException("Modrinth answered no project for " + project));
	}

	/**
	 * @param project a project's id
	 * @return its versions, newest first
	 * @throws IOException when Modrinth cannot be reached or answers with something else
	 */
	public @NotNull List<ModrinthVersion> versions(@NotNull String project) throws IOException {
		return FeedJson.read(fetcher.fetch(uri(project, "/version")), ModrinthVersion[].class)
				.map(List::of)
				.orElseThrow(() -> new IOException("Modrinth answered no versions for " + project));
	}

	private static URI uri(String project, String path) {
		return URI.create(PROJECTS + URLEncoder.encode(project, StandardCharsets.UTF_8) + path);
	}
}
