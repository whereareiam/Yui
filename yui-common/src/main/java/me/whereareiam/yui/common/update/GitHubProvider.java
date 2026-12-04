package me.whereareiam.yui.common.update;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.configura.Config;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.model.update.UpdateSource;
import me.whereareiam.yui.api.update.UpdateProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * Update provider for GitHub repositories: the latest release and the newest pre-release of a repository, from
 * GitHub's API.
 */
@Component
public class GitHubProvider implements UpdateProvider {
	private static final Configura JSON = Config.json();
	private static final String PROVIDER_ID = "github";
	private static final String DEFAULT_API_BASE = "https://api.github.com";
	private static final String API_BASE_PROPERTY = "yui.update.github.base-url";

	/** How many of the newest releases are read to find the newest pre-release. */
	private static final int RELEASES_READ = 30;

	@Override
	public String getId() {
		return PROVIDER_ID;
	}

	@Override
	public Optional<String> fetchLatest(UpdateSource source) throws IOException {
		String api = apiBase() + "/repos/" + source.getId() + "/releases/latest";

		try (InputStream in = request(api)) {
			GitHubRelease release = JSON.read(in, GitHubRelease.class);
			return Optional.ofNullable(release.getTagName());
		} catch (IOException e) {
			// If no releases exist, GitHub returns 404
			if (e.getMessage() != null && e.getMessage().contains("404")) return Optional.empty();

			throw e;
		}
	}

	@Override
	public @NotNull Optional<String> fetchLatestPreRelease(@NotNull UpdateSource source) throws IOException {
		String api = apiBase() + "/repos/" + source.getId() + "/releases?per_page=" + RELEASES_READ;

		try (InputStream in = request(api)) {
			GitHubRelease[] releases = JSON.read(in, GitHubRelease[].class);

			return Arrays.stream(releases)
					.filter(GitHubRelease::isPrerelease)
					.map(GitHubRelease::getTagName)
					.filter(Objects::nonNull)
					.findFirst();
		}
	}

	private InputStream request(String urlString) throws IOException {
		URL url = URI.create(urlString).toURL();

		HttpURLConnection conn = (HttpURLConnection) url.openConnection();
		conn.setRequestMethod("GET");
		conn.setConnectTimeout(8_000);
		conn.setReadTimeout(8_000);

		int responseCode = conn.getResponseCode();
		if (responseCode != 200) throw new IOException("HTTP " + responseCode + " for " + urlString);

		return conn.getInputStream();
	}

	private String apiBase() {
		String value = System.getProperty(API_BASE_PROPERTY, DEFAULT_API_BASE);
		if (value.endsWith("/")) return value.substring(0, value.length() - 1);

		return value;
	}

	/** A release as GitHub's API answers it, newest first in a list; its tag and whether it is a pre-release are read. */
	@Getter
	@JsonIgnoreProperties(ignoreUnknown = true)
	private static final class GitHubRelease {
		private final @Nullable String tagName;
		private final boolean prerelease;

		@JsonCreator
		private GitHubRelease(@JsonProperty("tag_name") @Nullable String tagName, @JsonProperty("prerelease") boolean prerelease) {
			this.tagName = tagName;
			this.prerelease = prerelease;
		}
	}

}
