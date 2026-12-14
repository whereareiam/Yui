package me.whereareiam.yui.assistant.transcript;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.messages.MessageSnapshot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A message reads with notes, each on a line of its own, of whom it replies to and what they said and of what it
 * forwards; the agent's own messages carry none.
 */
class MessageTextTest {
	private static final long YUI = 1L;
	private static final long MIRA = 2L;

	@Test
	void aReply_ShowsWhoItRepliesToAndWhatTheySaid() {
		Message answer = message(YUI, "Yui", "Try the blue launcher.");
		Message reply = message(MIRA, "mira", "which one?");
		when(reply.getReferencedMessage()).thenReturn(answer);

		assertEquals("[a reply to Yui, who wrote: \"Try the blue launcher.\"]\nwhich one?", MessageText.of(reply, YUI));
	}

	@Test
	void theAgentsOwnReply_CarriesNoNote() {
		Message question = message(MIRA, "mira", "which launcher?");
		Message answer = message(YUI, "Yui", "The blue one.");
		when(answer.getReferencedMessage()).thenReturn(question);

		assertEquals("The blue one.", MessageText.of(answer, YUI));
	}

	@Test
	void aForward_ShowsWhatItForwards_WithMentionsWrittenOut() {
		Message forward = message(MIRA, "mira", "");
		MessageSnapshot snapshot = mock(MessageSnapshot.class);
		when(snapshot.getContentRaw()).thenReturn("server is down, <@123> said");
		when(forward.getMessageSnapshots()).thenReturn(List.of(snapshot));

		assertEquals("[forwarded from elsewhere: \"server is down, <​@123> said\"]", MessageText.of(forward, YUI));
	}

	@Test
	void aForwardOfAnEmbedOnly_ShowsTheEmbed() {
		Message forward = message(MIRA, "mira", "look");
		MessageSnapshot snapshot = mock(MessageSnapshot.class);
		when(snapshot.getContentRaw()).thenReturn("");
		MessageEmbed embed = new EmbedBuilder().setTitle("Patch 1.2").setDescription("Fixes the launcher.").build();
		when(snapshot.getEmbeds()).thenReturn(List.of(embed));
		when(forward.getMessageSnapshots()).thenReturn(List.of(snapshot));

		assertEquals("[forwarded from elsewhere: \"Patch 1.2 — Fixes the launcher.\"]\nlook", MessageText.of(forward, YUI));
	}

	@Test
	void anExcerpt_IsCappedInLength() {
		Message answer = message(YUI, "Yui", "a".repeat(500));
		Message reply = message(MIRA, "mira", "ok");
		when(reply.getReferencedMessage()).thenReturn(answer);

		String text = MessageText.of(reply, YUI);

		String excerpt = text.substring(text.indexOf('"') + 1, text.lastIndexOf('"'));
		assertEquals(MessageText.EXCERPT, excerpt.length());
		assertTrue(excerpt.endsWith("…"), excerpt);
	}

	@Test
	void mentions_AreWrittenOut() {
		assertEquals("Nein, @​everyone und @​here schreibe ich nicht.",
				MessageText.harmless("Nein, @everyone und @here schreibe ich nicht."));
		assertEquals("<​@123> <​@!45> <​@&67> <​#89>", MessageText.harmless("<@123> <@!45> <@&67> <#89>"));
	}

	@Test
	void aTextWithoutMentions_StaysAsItIs() {
		assertEquals("mail@example.org and @hereford", MessageText.harmless("mail@example.org and @hereford"));
	}

	private static Message message(long id, String author, String content) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(id);
		when(user.getId()).thenReturn(String.valueOf(id));
		when(user.getEffectiveName()).thenReturn(author);
		Message message = mock(Message.class);
		when(message.getAuthor()).thenReturn(user);
		when(message.getContentDisplay()).thenReturn(content);

		return message;
	}
}
