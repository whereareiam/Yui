package me.whereareiam.yui.feeds.post;

import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.api.style.model.config.StyleColor;
import me.whereareiam.yui.feeds.FeedsTestbed;
import me.whereareiam.yui.feeds.api.model.FeedCommit;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import me.whereareiam.yui.feeds.model.EventFilter;
import me.whereareiam.yui.feeds.model.RouteEvents;
import me.whereareiam.yui.feeds.model.RouteSettings;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.List;
import java.util.Objects;

import static me.whereareiam.yui.feeds.FeedsTestbed.event;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An event's embed: Feeds' own, in the look of GitHub's posts in Discord, or the route's own for the event.
 */
class EventEmbedsTest {
	private final EventEmbeds embeds = new EventEmbeds(FeedsTestbed.TEXTS.getEmbeds());

	@Test
	void aPost_IsHeadedByItsSender_TitledByWhatHappened_AndSignedByItsProject() {
		MessageEmbed post = render(event(EventKind.PULL_REQUEST, EventAction.OPENED).summary("  Feeds post events.  "));

		MessageEmbed.AuthorInfo author = Objects.requireNonNull(post.getAuthor());
		assertEquals("asuna", author.getName());
		assertEquals("https://github.com/asuna", author.getUrl());
		assertEquals("https://avatars.example/asuna", author.getIconUrl());
		assertEquals("Pull request opened: #42 Add feeds", post.getTitle());
		assertEquals("https://github.com/whereareiam/Yui/pull/42", post.getUrl());
		assertEquals("Feeds post events.", post.getDescription());
		assertEquals("whereareiam/Yui", Objects.requireNonNull(post.getFooter()).getText());
		assertEquals(new Color(0x38C172), post.getColor());
	}

	@Test
	void anIssue_ShowsAPlainExcerpt_AndItsLabelsBesideItsProject() {
		MessageEmbed post = render(event(EventKind.ISSUE, EventAction.OPENED)
				.summary("### Theme version\n\n1.8.0\n\n### Forgejo version\n\n17.0.1")
				.label("bug")
				.label("forms"));

		assertEquals("Issue opened: #42 Add feeds", post.getTitle());
		assertEquals("Theme version: 1.8.0 · Forgejo version: 17.0.1", post.getDescription());
		assertEquals("whereareiam/Yui · bug, forms", Objects.requireNonNull(post.getFooter()).getText());
		assertEquals(new Color(0xEB6420), post.getColor());
	}

	@Test
	void aPush_NamesItsRepositoryAndBranch_ListsItsCommits_AndIsSignedByNothing() {
		FeedEvent.FeedEventBuilder push = event(EventKind.PUSH, EventAction.PUSHED).title(null).reference(null).branch("dev");
		for (int commit = 0; commit < 7; commit++) push.commit(FeedCommit.builder()
				.sha("abcdef" + commit + "99")
				.url("https://c/" + commit)
				.message("Commit " + commit + "\n\nBody")
				.author("asuna")
				.build());

		MessageEmbed post = render(push);

		assertEquals("[Yui:dev] 7 new commits", post.getTitle());
		String[] lines = Objects.requireNonNull(post.getDescription()).split("\n");
		assertEquals(EventValues.COMMITS + 1, lines.length);
		assertEquals("[`abcdef0`](https://c/0) Commit 0 - asuna", lines[0]);
		assertEquals("… and 2 more commits", lines[EventValues.COMMITS]);
		assertNull(post.getFooter());
		assertEquals(new Color(0x7289DA), post.getColor());
	}

	@Test
	void aForcePush_TellsWhereTheBranchPointsNow_AndIsSigned() {
		MessageEmbed post = render(event(EventKind.PUSH, EventAction.FORCED).branch("fix/x").head("dee4b4d0123"));

		assertEquals("Branch fix/x was force-pushed to `dee4b4d`", post.getTitle());
		assertEquals("whereareiam/Yui", Objects.requireNonNull(post.getFooter()).getText());
		assertEquals(new Color(0xE03C31), post.getColor());
	}

	@Test
	void aMergedPullRequest_NamesItsBase_OnlyWhenItIsNotTheDefaultBranch() {
		FeedProject project = FeedProject.builder().name("whereareiam/Yui").url("https://github.com/whereareiam/Yui")
				.visibility(Visibility.PUBLIC).defaultBranch("dev").build();

		MessageEmbed intoDefault = render(event(EventKind.PULL_REQUEST, EventAction.MERGED).project(project).base("dev"));
		MessageEmbed intoOther = render(event(EventKind.PULL_REQUEST, EventAction.MERGED).project(project).base("release"));

		assertEquals("Pull request merged: #42 Add feeds", intoDefault.getTitle());
		assertEquals("Pull request merged into release: #42 Add feeds", intoOther.getTitle());
		assertEquals(new Color(0x6F42C1), intoOther.getColor());
	}

	@Test
	void aStarOrFork_IsTitledByItsRepository_WithNothingBelow() {
		MessageEmbed star = render(event(EventKind.STAR, null).title(null).reference(null).url(null));
		MessageEmbed fork = render(event(EventKind.FORK, null).title("asuna/Yui").reference(null).url("https://github.com/asuna/Yui"));

		assertEquals("[whereareiam/Yui] New star added", star.getTitle());
		assertEquals("https://github.com/whereareiam/Yui", star.getUrl());
		assertNull(star.getFooter());
		assertNull(star.getColor());
		assertEquals("[whereareiam/Yui] Fork created: asuna/Yui", fork.getTitle());
		assertEquals("https://github.com/asuna/Yui", fork.getUrl());
		assertNull(fork.getFooter());
	}

	@Test
	void aFailedWorkflow_TellsItsBranch() {
		MessageEmbed post = render(event(EventKind.WORKFLOW_FAILED, null).title("Build").reference(null).branch("dev"));

		assertEquals("Workflow failed: Build", post.getTitle());
		assertEquals("on dev", post.getDescription());
		assertEquals(new Color(0xF85149), post.getColor());
	}

	@Test
	void aRoutesOwnEmbed_TakesWhatItLeavesUnsetFromFeeds_AndInsertsTheSourcesDetails() {
		Embed closed = Embed.of("feeds:issue.closed");
		closed.setColor(StyleColor.hex("#24292F"));
		closed.setDescription("Milestone: {github.issue.milestone.title}");
		RouteSettings route = route(new RouteEvents.Entry(EventFilter.of("issue.closed"), closed));

		MessageEmbed post = embeds.render(route, event(EventKind.ISSUE, EventAction.CLOSED)
				.detail("issue.milestone.title", "1.9.0")
				.build()).orElseThrow();

		assertEquals("Issue closed: #42 Add feeds", post.getTitle());
		assertEquals("Milestone: 1.9.0", post.getDescription());
		assertEquals(new Color(0x24292F), post.getColor());
	}

	@Test
	void aRoutesEmbed_ThatInsertsAValueNoEventGives_IsAFault() {
		Embed wrong = Embed.of("feeds:issue");
		wrong.setDescription("{milestone}");
		RouteSettings route = route(new RouteEvents.Entry(EventFilter.of("issue.opened"), wrong));

		assertEquals(List.of("issue.opened: description: {milestone} is a value nothing gives"), embeds.faults(route));
		assertTrue(embeds.faults(route(new RouteEvents.Entry(EventFilter.of("pull_request"), null))).isEmpty());
	}

	private MessageEmbed render(FeedEvent.FeedEventBuilder event) {
		FeedEvent built = event.build();
		RouteSettings route = route(new RouteEvents.Entry(EventFilter.of(built.getKind().getKey()), null));

		return embeds.render(route, built).orElseThrow();
	}

	private static RouteSettings route(RouteEvents.Entry entry) {
		return RouteSettings.builder().events(new RouteEvents(List.of(entry))).channel(ChannelRef.of("development")).build();
	}
}
