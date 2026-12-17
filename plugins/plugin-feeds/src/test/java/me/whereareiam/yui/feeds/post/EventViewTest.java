package me.whereareiam.yui.feeds.post;

import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.common.config.template.SettingsTemplate;
import me.whereareiam.yui.common.message.MessageConfiguration;
import me.whereareiam.yui.common.message.PluginTextLayers;
import me.whereareiam.yui.common.message.SemanticaTextService;
import me.whereareiam.yui.feeds.FeedsTestbed;
import me.whereareiam.yui.feeds.api.model.FeedCommit;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedSource;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Color;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import static me.whereareiam.yui.feeds.FeedsTestbed.event;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Renders an event's post.
 */
class EventViewTest {
	private final EventView view = new EventView(new KeyTextService(), FeedsTestbed.embeds());

	private static final FeedSource FORGEJO = FeedSource.builder().key("forgejo").name("Forgejo").build();

	private static FeedEvent.FeedEventBuilder projectEvent(EventKind kind, @Nullable EventAction action) {
		return event(kind, action).source(FORGEJO);
	}

	@Test
	void aPost_IsHeadedByItsProject_TitledByWhatHappened_AndSignedByItsSender() {
		FeedEvent opened = projectEvent(EventKind.PULL_REQUEST, EventAction.OPENED).summary("  Feeds post events.  ").build();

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
		FeedEvent merged = projectEvent(EventKind.PULL_REQUEST, EventAction.MERGED).branch("feature/feeds").base("dev").build();

		MessageEmbed post = view.render(merged);

		assertEquals("feeds.posts.pull-request.merged-into #42 dev", post.getTitle());
		assertEquals("Add feeds", post.getDescription());
		assertEquals("asuna · feeds.posts.pull-request.branches feature/feeds dev", Objects.requireNonNull(post.getFooter()).getText());
	}

	@Test
	void aPush_ListsItsFirstCommits_EachLinked_AndHowManyMore() {
		FeedEvent.FeedEventBuilder push = projectEvent(EventKind.PUSH, null).title(null).reference(null).branch("dev");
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
	void aProjectHeading_ColoursOnlyOutcomes() {
		assertEquals(new Color(0x3FB950), view.render(projectEvent(EventKind.RELEASE, EventAction.PUBLISHED).build()).getColor());
		assertEquals(new Color(0xA371F7), view.render(projectEvent(EventKind.PULL_REQUEST, EventAction.MERGED).build()).getColor());
		assertEquals(new Color(0xF85149), view.render(projectEvent(EventKind.WORKFLOW_FAILED, null).build()).getColor());

		assertNull(view.render(projectEvent(EventKind.PULL_REQUEST, EventAction.OPENED).build()).getColor());
		assertNull(view.render(projectEvent(EventKind.PULL_REQUEST, EventAction.APPROVED).build()).getColor());
		assertNull(view.render(projectEvent(EventKind.PUSH, null).branch("dev").build()).getColor());
	}

	@Test
	void aLongSummary_IsCutAtASpace() {
		String summary = "word ".repeat(100);

		FeedEvent opened = projectEvent(EventKind.ISSUE, EventAction.OPENED).summary(summary).build();

		String shown = Objects.requireNonNull(view.render(opened).getDescription());

		assertTrue(shown.length() <= EventView.SUMMARY, shown);
		assertTrue(shown.endsWith("word…"), shown);
	}

	@Test
	void aStar_HasNoDescription() {
		assertNull(view.render(projectEvent(EventKind.STAR, null).title(null).reference(null).build()).getDescription());
	}

	@Nested
	class SenderHeading {
		private Semantica semantica;
		private EventView activity;

		@BeforeEach
		void setUp(@TempDir Path folder) {
			semantica = new MessageConfiguration().semantica(List.of(), folder.resolve("messages"));
			new PluginTextLayers(semantica).add("feeds", EventView.class, folder.resolve("feeds"));
			Settings settings = new SettingsTemplate().supply(new Settings());
			activity = new EventView(new SemanticaTextService(semantica, FeedsTestbed.provider(mock()),
					FeedsTestbed.provider(settings)), FeedsTestbed.embeds());
		}

		@AfterEach
		void close() {
			semantica.close();
		}

		@Test
		void aPush_LinksTheSenderAndCommit_WithoutRepeatingTheAuthor() {
			FeedEvent push = event(EventKind.PUSH, null)
					.senderUrl("https://github.com/asuna")
					.senderAvatar("https://avatars.githubusercontent.com/u/42")
					.branch("dev")
					.url("https://github.com/whereareiam/Yui/compare/a...b")
					.commit(commit("Asuna"))
					.build();

			MessageEmbed post = activity.render(push);

			assertEquals("asuna", Objects.requireNonNull(post.getAuthor()).getName());
			assertEquals(push.getSenderUrl(), post.getAuthor().getUrl());
			assertEquals(push.getSenderAvatar(), post.getAuthor().getIconUrl());
			assertEquals(push.getUrl(), post.getUrl());
			assertEquals("[whereareiam/Yui:dev] 1 new commit", post.getTitle());
			assertEquals("[`bf28934`](https://github.com/c/1) Add feeds", post.getDescription());
			assertEquals(new Color(0x2F81F7), post.getColor());
			assertNull(post.getFooter());
		}

		@Test
		void aPush_KeepsOtherAuthorsAndTheCount() {
			FeedEvent push = event(EventKind.PUSH, null).branch("dev").commit(commit("kirito")).commit(commit(null)).build();

			MessageEmbed post = activity.render(push);

			assertEquals("[whereareiam/Yui:dev] 2 new commits", post.getTitle());
			assertEquals("[`bf28934`](https://github.com/c/1) Add feeds · kirito\n[`bf28934`](https://github.com/c/1) Add feeds",
					post.getDescription());
		}

		@Test
		void aLongBranch_LeavesTheCountAndClosingBracketIntact() {
			FeedEvent push = event(EventKind.PUSH, null).branch("x".repeat(300)).commit(commit("asuna")).build();

			String title = Objects.requireNonNull(activity.render(push).getTitle());

			assertEquals(MessageEmbed.TITLE_MAX_LENGTH, title.length());
			assertTrue(title.endsWith("…] 1 new commit"));
		}

		@Test
		void anOpenedIssue_KeepsTheTitleAndTheExcerpt() {
			FeedEvent opened = event(EventKind.ISSUE, EventAction.OPENED).summary("  Keep this excerpt.  ").build();

			MessageEmbed post = activity.render(opened);

			assertEquals("[whereareiam/Yui] Opened issue #42", post.getTitle());
			assertEquals("Add feeds\nKeep this excerpt.", post.getDescription());
		}

		@Test
		void aMerge_ShowsTheTitleAndBothBranches() {
			FeedEvent merged = event(EventKind.PULL_REQUEST, EventAction.MERGED).branch("feature/feeds").base("dev").build();

			MessageEmbed post = activity.render(merged);

			assertEquals("[whereareiam/Yui] Merged PR #42", post.getTitle());
			assertEquals("Add feeds\n`feature/feeds` → `dev`", post.getDescription());
			assertEquals(new Color(0xA371F7), post.getColor());
			assertNull(post.getFooter());
		}

		@Test
		void aClosedIssue_LeavesTheTitleInTheBody_EvenWithoutASender() {
			MessageEmbed post = activity.render(event(EventKind.ISSUE, EventAction.CLOSED).sender(null).build());

			assertNull(post.getAuthor());
			assertEquals("[whereareiam/Yui] Closed issue #42", post.getTitle());
			assertEquals("Add feeds", post.getDescription());
			assertEquals(new Color(0x8250DF), post.getColor());
			assertNull(post.getFooter());
		}

		private static FeedCommit commit(@Nullable String author) {
			return FeedCommit.builder()
					.sha("bf289342")
					.message("Add feeds\n\nBody")
					.author(author)
					.url("https://github.com/c/1")
					.build();
		}
	}
}
