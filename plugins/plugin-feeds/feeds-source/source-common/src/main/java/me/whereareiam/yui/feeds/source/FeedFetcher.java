package me.whereareiam.yui.feeds.source;

import me.whereareiam.yui.api.BuildConfig;
import me.whereareiam.yui.api.scheduler.Scheduler;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Fetches what a polling source reads, such as a news feed or a project's versions, over HTTP on Yui's scheduler. It
 * names itself as Yui and the source, as services such as Modrinth ask of every client.
 */
public final class FeedFetcher {
	private static final Duration TIMEOUT = Duration.ofSeconds(30);

	private final @NotNull HttpClient client;
	private final @NotNull String agent;

	/**
	 * @param scheduler the source's scheduler, on which the requests run
	 * @param source    the source's name, such as {@code feeds-modrinth}
	 */
	public FeedFetcher(@NotNull Scheduler scheduler, @NotNull String source) {
		this.client = HttpClient.newBuilder()
				.executor(work -> scheduler.run("fetch for " + source, work))
				.followRedirects(HttpClient.Redirect.NORMAL)
				.connectTimeout(TIMEOUT)
				.build();
		this.agent = "whereareiam/Yui/" + BuildConfig.VERSION + " (" + source + ")";
	}

	/**
	 * Fetches a document; call it from a job of the scheduler, never from a thread of JDA's.
	 *
	 * @param uri where it is
	 * @return its body
	 * @throws IOException when it cannot be fetched, or the service answers with an error
	 */
	public byte @NotNull [] fetch(@NotNull URI uri) throws IOException {
		HttpRequest request = HttpRequest.newBuilder(uri).timeout(TIMEOUT).header("User-Agent", agent).GET().build();
		HttpResponse<byte[]> response;
		try {
			response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new IOException("Fetching " + uri + " was interrupted", interrupted);
		}

		if (response.statusCode() >= 300) throw new IOException(uri + " answered " + response.statusCode());

		return response.body();
	}
}
