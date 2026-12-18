package me.whereareiam.yui.feeds.post;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.feeds.FeedsTestbed;
import me.whereareiam.yui.feeds.api.model.FeedCommit;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.Objects;

import static me.whereareiam.yui.feeds.FeedsTestbed.event;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Renders an event's post.
 */
class EventViewTest {
	private final EventView view = new EventView(new KeyTextService(), FeedsTestbed.embeds());

	@Test
	void aPost_IsHeadedByItsSender_TitledByWhatHappened_AndSignedByItsProject() {
		FeedEvent opened = event(EventKind.PULL_REQUEST, EventAction.OPENED).summary("  Feeds post events.  ").build();

		MessageEmbed post = view.render(opened);

		MessageEmbed.AuthorInfo author = Objects.requireNonNull(post.getAuthor());
		assertEquals("asuna", author.getName());
		assertEquals("https://github.com/asuna", author.getUrl());
		assertEquals("https://avatars.example/asuna", author.getIconUrl());
		assertEquals("feeds.posts.pull-request.opened #42 Add feeds", post.getTitle());
		assertEquals("https://github.com/whereareiam/Yui/pull/42", post.getUrl());
		assertEquals("Feeds post events.", post.getDescription());
		assertEquals("whereareiam/Yui", Objects.requireNonNull(post.getFooter()).getText());
	}

	@Test
	void aPush_IsSignedByNothing_SinceItsTitleNamesTheRepository_ButAForcePushIs() {
		FeedEvent push = event(EventKind.PUSH, EventAction.PUSHED).branch("dev").commit(commit(0)).build();
		FeedEvent forced = event(EventKind.PUSH, EventAction.FORCED).branch("fix/x").head("dee4b4d0123").build();

		assertNull(view.render(push).getFooter());
		assertEquals("whereareiam/Yui", Objects.requireNonNull(view.render(forced).getFooter()).getText());
		assertNull(view.render(forced).getDescription());
	}

	@Test
	void aPush_ListsItsFirstCommits_EachLinked_AndHowManyMore() {
		FeedEvent.FeedEventBuilder push = event(EventKind.PUSH, EventAction.PUSHED).title(null).reference(null).branch("dev");
		for (int commit = 0; commit < 7; commit++) push.commit(commit(commit));

		String[] lines = Objects.requireNonNull(view.render(push.build()).getDescription()).split("\n");

		assertEquals(EventView.COMMITS + 1, lines.length);
		assertEquals("feeds.posts.push.commit abcdef1 https://c/0 Commit 0 asuna", lines[0]);
		assertEquals("feeds.posts.push.more 2", lines[EventView.COMMITS]);
	}

	@Test
	void aCommitsFirstLine_IsCutAsGitHubCutsIt() {
		String line = "Let feeds post events in the look of GitHub's own posts in Discord";

		String shown = EventView.commitLine(line + "\n\nWhy it changed");

		assertEquals(EventView.COMMIT_LINE, shown.length());
		assertEquals(line.substring(0, EventView.COMMIT_LINE - 1) + "…", shown);
		assertEquals("Add feeds", EventView.commitLine("Add feeds\n\nBody"));
	}

	@Test
	void anIssue_ShowsAPlainExcerpt_AndItsLabelsBesideItsProject() {
		FeedEvent opened = event(EventKind.ISSUE, EventAction.OPENED)
				.summary("### Theme version\n\n1.8.0\n\n### Forgejo version\n\n17.0.1")
				.label("bug")
				.label("forms")
				.build();

		MessageEmbed post = view.render(opened);

		assertEquals("Theme version: 1.8.0 · Forgejo version: 17.0.1", post.getDescription());
		assertEquals("whereareiam/Yui · bug, forms", Objects.requireNonNull(post.getFooter()).getText());
	}

	@Test
	void aLongSummary_IsCutAtASpace() {
		FeedEvent opened = event(EventKind.ISSUE, EventAction.OPENED).summary("word ".repeat(100)).build();

		String shown = Objects.requireNonNull(view.render(opened).getDescription());

		assertTrue(shown.length() <= EventView.EXCERPT, shown);
		assertTrue(shown.endsWith("word…"), shown);
	}

	@Test
	void eachKindAndAction_HasGitHubsColour_AndOtherPostsNone() {
		assertEquals(new Color(0xEB6420), color(event(EventKind.ISSUE, EventAction.OPENED)));
		assertEquals(new Color(0x000000), color(event(EventKind.ISSUE, EventAction.CLOSED)));
		assertEquals(new Color(0x38C172), color(event(EventKind.PULL_REQUEST, EventAction.OPENED)));
		assertEquals(new Color(0x000000), color(event(EventKind.PULL_REQUEST, EventAction.CLOSED)));
		assertEquals(new Color(0x6F42C1), color(event(EventKind.PULL_REQUEST, EventAction.MERGED)));
		assertEquals(new Color(0xC0E5A3), color(event(EventKind.COMMENT, EventAction.ON_ISSUE)));
		assertEquals(new Color(0x7289DA), color(event(EventKind.PUSH, EventAction.PUSHED).branch("dev")));
		assertEquals(new Color(0xE03C31), color(event(EventKind.PUSH, EventAction.FORCED).branch("dev")));
		assertEquals(new Color(0x3FB950), color(event(EventKind.RELEASE, EventAction.PUBLISHED)));
		assertEquals(new Color(0xF85149), color(event(EventKind.WORKFLOW_FAILED, null)));

		assertNull(color(event(EventKind.STAR, null)));
		assertNull(color(event(EventKind.FORK, null)));
		assertNull(color(event(EventKind.WATCH, null)));
		assertNull(color(event(EventKind.PULL_REQUEST, EventAction.APPROVED)));
	}

	@Test
	void aStarOrFork_IsTitledByItsRepository_WithNothingBelow() {
		MessageEmbed star = view.render(event(EventKind.STAR, null).title(null).reference(null).build());
		MessageEmbed fork = view.render(event(EventKind.FORK, null).title("asuna/Yui").reference(null).build());

		assertNull(star.getDescription());
		assertNull(star.getFooter());
		assertNull(fork.getDescription());
		assertNull(fork.getFooter());
	}

	private Color color(FeedEvent.FeedEventBuilder event) {
		return view.render(event.build()).getColor();
	}

	private static FeedCommit commit(int number) {
		return FeedCommit.builder()
				.sha("abcdef123456" + number)
				.message("Commit " + number + "\n\nBody")
				.author("asuna")
				.url("https://c/" + number)
				.build();
	}
}
