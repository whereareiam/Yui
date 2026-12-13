package me.whereareiam.yui.common.conversation.closing;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.components.tree.MessageComponentTree;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A transcript holds the messages of its conversation alone, each as it reads, embeds included, and its file name says
 * whose conversation it was and when it closed.
 */
class ConversationTranscriptTest {
	private static final ZonedDateTime CLOSED = ZonedDateTime.of(2026, 12, 13, 14, 30, 0, 0, ZoneOffset.UTC);

	@Test
	void theName_IsTheChannelsAndTheTimeItClosed() {
		assertEquals("room-mira-2026-12-13-1430.txt", ConversationTranscript.fileName("Room · Mira", "rooms", CLOSED));
		assertEquals("ticket-socialismus-help-mira-2026-12-13-1430.txt",
				ConversationTranscript.fileName("ticket-Socialismus help-mira", "tickets", CLOSED));
	}

	@Test
	void lettersOfAnyScript_StayInTheName() {
		assertEquals("комната-миша-2026-12-13-1430.txt", ConversationTranscript.fileName("Комната · Миша", "rooms", CLOSED));
	}

	@Test
	void aNameWithoutLetters_GivesThePurpose() {
		assertEquals("rooms-2026-12-13-1430.txt", ConversationTranscript.fileName("· ·", "rooms", CLOSED));
	}

	@Test
	void onlyTheMessagesSinceTheConversationOpened_AreItsOwn() {
		Instant opened = Instant.parse("2026-12-13T19:00:00Z");
		Predicate<Message> own = ConversationTranscript.since(opened);

		assertTrue(own.test(message("Mira", "hi", "2026-12-13T19:05:00Z", List.of(), null)));
		assertTrue(own.test(message("Mira", "hi", "2026-12-13T18:59:58Z", List.of(), null)));
		assertFalse(own.test(message("Yui-chan", "old", "2024-02-16T13:45:00Z", List.of(), null)));
	}

	@Test
	void anEmbed_IsWrittenWithItsTitleDescriptionAndFields_AndAnEmptyMessageLeftOut() {
		MessageEmbed welcome = new EmbedBuilder().setTitle("Welcome").setDescription("Pick the language\nyou speak best.")
				.addField("Spoken", "Deutsch", false).build();
		StringSelectMenu menu = StringSelectMenu.create("languages")
				.addOptions(SelectOption.of("Deutsch", "de").withDefault(true), SelectOption.of("English", "en")).build();

		String text = ConversationTranscript.text(List.of(
				message("Mira", "danke!", "2026-12-13T19:03:00Z", List.of(), null),
				message("Yui-chan", "", "2026-12-13T19:02:00Z", List.of(), null),
				message("Yui-chan", "", "2026-12-13T19:01:00Z", List.of(welcome), menu)));

		assertEquals("""
				[2026-12-13 19:01] Yui-chan:
				    Welcome
				    Pick the language
				    you speak best.
				    Spoken: Deutsch
				    > Deutsch
				[2026-12-13 19:03] Mira: danke!
				""", text);
	}

	private static Message message(String author, String content, String at, List<MessageEmbed> embeds, StringSelectMenu menu) {
		User user = mock(User.class);
		when(user.getName()).thenReturn(author);
		Message message = mock(Message.class);
		when(message.getAuthor()).thenReturn(user);
		when(message.getContentDisplay()).thenReturn(content);
		when(message.getTimeCreated()).thenReturn(OffsetDateTime.parse(at));
		when(message.getEmbeds()).thenReturn(embeds);
		MessageComponentTree tree = MessageComponentTree.of(menu == null ? List.of() : List.of(ActionRow.of(menu)));
		when(message.getComponentTree()).thenReturn(tree);

		return message;
	}
}
