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
	void aPost_IsHeadedByItsProject_TitledByWhatHappened_AndSignedByItsSender() {
		FeedEvent opened = event(EventKind.PULL_REQUEST, EventAction.OPENED).summary("  Feeds post events.  ").build();

		MessageEmbed post = view.render(opened);

		assertEquals("whereareiam/Yui", Objects.requireNonNull(post.getAuthor()).getName());
		assertEquals("https://github.com/whereareiam/Yui", post.getAuthor().getUrl());
		assertEquals("feeds.posts.pull-request.opened #42 Add feeds", post.getTitle());
		assertEquals("https://github.com/whereareiam/Yui/pull/42", post.getUrl());
		assertEquals("Feeds post events.", post.getDescription());
		assertEquals("asuna", Objects.requireNonNull(post.getFooter()).getText());
	}

	@Test
	void aMergedPullRequest_IsTitledByItsNumberAndBase_TellsItsTitle_AndShowsItsBranches() {
		FeedEvent merged = event(EventKind.PULL_REQUEST, EventAction.MERGED).branch("feature/feeds").base("dev").build();

		MessageEmbed post = view.render(merged);

		assertEquals("feeds.posts.pull-request.merged-into #42 dev", post.getTitle());
		assertEquals("Add feeds", post.getDescription());
		assertEquals("asuna · feeds.posts.pull-request.branches feature/feeds dev", Objects.requireNonNull(post.getFooter()).getText());
	}

	@Test
	void aPush_ListsItsFirstCommits_EachLinked_AndHowManyMore() {
		FeedEvent.FeedEventBuilder push = event(EventKind.PUSH, null).title(null).reference(null).branch("dev");
		for (int commit = 0; commit < 7; commit++) {
			String message = "Commit " + commit + "\n\nBody";
			String url = "https://c/" + commit;
			push.commit(FeedCommit.builder().sha("abcdef123456" + commit).message(message).author("asuna").url(url).build());
		}

		String[] lines = Objects.requireNonNull(view.render(push.build()).getDescription()).split("\n");

		assertEquals(EventView.COMMITS + 1, lines.length);
		assertEquals("feeds.posts.commit abcdef1 https://c/0 Commit 0 asuna", lines[0]);
		assertEquals("feeds.posts.more-commits 2", lines[EventView.COMMITS]);
	}

	@Test
	void onlyAnOutcome_HasAColour() {
		assertEquals(new Color(0x3FB950), view.render(event(EventKind.RELEASE, EventAction.PUBLISHED).build()).getColor());
		assertEquals(new Color(0xA371F7), view.render(event(EventKind.PULL_REQUEST, EventAction.MERGED).build()).getColor());
		assertEquals(new Color(0xF85149), view.render(event(EventKind.WORKFLOW_FAILED, null).build()).getColor());

		assertNull(view.render(event(EventKind.PULL_REQUEST, EventAction.OPENED).build()).getColor());
		assertNull(view.render(event(EventKind.PULL_REQUEST, EventAction.APPROVED).build()).getColor());
		assertNull(view.render(event(EventKind.PUSH, null).branch("dev").build()).getColor());
	}

	@Test
	void aLongSummary_IsCutAtASpace() {
		String summary = "word ".repeat(100);

		FeedEvent opened = event(EventKind.ISSUE, EventAction.OPENED).summary(summary).build();

		String shown = Objects.requireNonNull(view.render(opened).getDescription());

		assertTrue(shown.length() <= EventView.SUMMARY, shown);
		assertTrue(shown.endsWith("word…"), shown);
	}

	@Test
	void aStar_HasNoDescription() {
		assertNull(view.render(event(EventKind.STAR, null).title(null).reference(null).build()).getDescription());
	}
}
