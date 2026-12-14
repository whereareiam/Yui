package me.whereareiam.yui.feeds.post;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.feeds.FeedsTestbed;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Renders a release as an announcement: the notes' heading and first paragraph, and buttons to what the event knows.
 */
class AnnouncementViewTest {
	private static final String NOTES = """
			<!-- release-notes:start -->
			# Update 3.0.1 - Fixes for Logins

			Identica 3.0.1 fixes players left without a prompt
			on the auth server.

			## Highlights

			* Fewer ways for a login to go wrong.
			<!-- release-notes:end -->
			""";

	private final AnnouncementView view = new AnnouncementView(new KeyTextService());

	@Test
	void notesWithAHeading_AreAnnouncedByTheirHeadingAndFirstParagraph() {
		MessageCreateData post = view.render(release(EventAction.PUBLISHED, NOTES, "https://identica.whereareiam.me").build()).build();

		assertEquals("""
				# Update 3.0.1 - Fixes for Logins

				Identica 3.0.1 fixes players left without a prompt
				on the auth server.""", post.getContent());
	}

	@Test
	void notesWithoutAHeading_AreHeadedByTheProjectAndTheRelease() {
		MessageCreateData post = view.render(release(EventAction.PRERELEASED, "## Fixes\n\n* Logins work again.", null).build()).build();

		assertEquals("feeds.posts.announcement.prereleased Identica 3.0.1\n\n* Logins work again.", post.getContent());
	}

	@Test
	void theButtons_LinkTheHomepage_TheChangesSinceThePreviousRelease_AndTheRelease() {
		FeedEvent release = release(EventAction.PUBLISHED, NOTES, "https://identica.whereareiam.me")
				.previous("3.0.0")
				.changes("https://github.com/whereareiam/Identica/compare/3.0.0...3.0.1")
				.build();

		List<Button> buttons = buttons(view.render(release).build());

		assertEquals(List.of("feeds.posts.announcement.download", "feeds.posts.announcement.changes 3.0.0",
				"feeds.posts.announcement.notes"), buttons.stream().map(Button::getLabel).toList());
		assertEquals(List.of("https://identica.whereareiam.me", "https://github.com/whereareiam/Identica/compare/3.0.0...3.0.1",
				"https://github.com/whereareiam/Identica/releases/tag/3.0.1"), buttons.stream().map(Button::getUrl).toList());
	}

	@Test
	void aButton_IsLeftOut_WhereTheEventKnowsNoPlaceForIt() {
		List<Button> buttons = buttons(view.render(release(EventAction.PUBLISHED, null, null).build()).build());

		assertEquals(List.of("feeds.posts.announcement.notes"), buttons.stream().map(Button::getLabel).toList());
	}

	@Test
	void aLongFirstParagraph_IsShortened() {
		String paragraph = "word ".repeat(AnnouncementView.PARAGRAPH);
		MessageCreateData post = view.render(release(EventAction.PUBLISHED, "# Heading\n\n" + paragraph, null).build()).build();

		assertTrue(post.getContent().length() < AnnouncementView.PARAGRAPH + 20);
		assertTrue(post.getContent().endsWith("…"));
	}

	private static List<Button> buttons(MessageCreateData post) {
		return post.getComponents().stream().map(component -> (ActionRow) component).flatMap(row -> row.getButtons().stream()).toList();
	}

	private static FeedEvent.FeedEventBuilder release(EventAction action, String notes, String homepage) {
		return FeedEvent.builder()
				.source(FeedsTestbed.GITHUB)
				.kind(EventKind.RELEASE)
				.action(action)
				.project(FeedProject.builder()
						.name("whereareiam/Identica")
						.url("https://github.com/whereareiam/Identica")
						.visibility(Visibility.PUBLIC)
						.homepage(homepage)
						.build())
				.reference("3.0.1")
				.url("https://github.com/whereareiam/Identica/releases/tag/3.0.1")
				.summary(notes);
	}
}
