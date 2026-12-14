package me.whereareiam.yui.feeds.source.forgejo;

import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.type.Visibility;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Finds where an instance lists a repository's releases, beside the repository's own address.
 */
class ForgejoReleasesTest {
	@Test
	void aRepository_IsListedByTheApiOfItsInstance() {
		assertEquals(Optional.of(URI.create("https://forge.example/git/api/v1/repos/arcadeya/yui/releases?limit=30")),
				ForgejoReleases.releases(project("arcadeya/yui", "https://forge.example/git/arcadeya/yui")));
	}

	@Test
	void anAddressThatDoesNotEndWithTheName_IsListedNowhere() {
		assertEquals(Optional.empty(), ForgejoReleases.releases(project("arcadeya/yui", "https://forge.example/other")));
	}

	private static FeedProject project(String name, String url) {
		return FeedProject.builder().name(name).url(url).visibility(Visibility.PUBLIC).build();
	}
}
