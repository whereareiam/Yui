package me.whereareiam.yui.assistant.transcript;

import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.parley.model.chat.Utterance;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageHistory;
import net.dv8tion.jda.api.entities.SelfUser;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.messages.MessageSnapshot;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The history an agent reads keeps replies with what they reply to, and forwards with what they forward.
 */
class DiscordTranscriptTest {
	private static final long YUI = 1L;

	@Test
	void theAgentsOwnRepliesInTheHistory_CarryNoNote() {
		Message question = message(2L, "purpurcof", "не ебу");
		Message answer = message(YUI, "Yui", "Даниил, я не люблю такие слова.");
		when(answer.getReferencedMessage()).thenReturn(question);

		List<Utterance> read = transcript(List.of(answer, question))
				.recent(new Exchange("10", ChatScope.channel("100"), new Speaker("2", "purpurcof"), "?"), 30);

		assertEquals("Даниил, я не люблю такие слова.", read.getLast().getText());
		assertTrue(read.stream().filter(Utterance::isFromAgent).noneMatch(line -> line.getText().startsWith("[")));
	}

	@Test
	void aReplyInTheHistory_AndAForwardWithoutText_AreRead() {
		Message answer = message(YUI, "Yui", "Try the blue launcher.");
		Message reply = message(2L, "mira", "which one?");
		when(reply.getReferencedMessage()).thenReturn(answer);
		Message forward = message(2L, "mira", "");
		MessageSnapshot snapshot = mock(MessageSnapshot.class);
		when(snapshot.getContentRaw()).thenReturn("server is down");
		when(forward.getMessageSnapshots()).thenReturn(List.of(snapshot));
		Message image = message(2L, "mira", "");

		List<Utterance> read = transcript(List.of(image, forward, reply, answer))
				.recent(new Exchange("10", ChatScope.channel("100"), new Speaker("2", "mira"), "?"), 30);

		assertEquals(List.of("Try the blue launcher.", "[a reply to Yui, who wrote: \"Try the blue launcher.\"]\nwhich one?",
				"[forwarded from elsewhere: \"server is down\"]"), read.stream().map(Utterance::getText).toList());
		assertTrue(read.getFirst().isFromAgent());
	}

	private static DiscordTranscript transcript(List<Message> newestFirst) {
		MessageHistory history = mock(MessageHistory.class);
		when(history.getRetrievedHistory()).thenReturn(newestFirst);
		MessageHistory.MessageRetrieveAction action = mock(MessageHistory.MessageRetrieveAction.class);
		when(action.complete()).thenReturn(history);
		MessageChannel channel = mock(MessageChannel.class);
		when(channel.getHistoryBefore("10", 30)).thenReturn(action);
		SelfUser self = mock(SelfUser.class);
		when(self.getIdLong()).thenReturn(YUI);
		JDA jda = mock(JDA.class);
		when(jda.getChannelById(MessageChannel.class, "100")).thenReturn(channel);
		when(jda.getSelfUser()).thenReturn(self);

		return new DiscordTranscript(jda);
	}

	private static Message message(long id, String author, String content) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(id);
		when(user.getId()).thenReturn(String.valueOf(id));
		when(user.getEffectiveName()).thenReturn(author);
		Message message = mock(Message.class);
		when(message.getAuthor()).thenReturn(user);
		when(message.getContentDisplay()).thenReturn(content);
		when(message.getTimeCreated()).thenReturn(OffsetDateTime.parse("2026-12-13T19:00:00Z"));

		return message;
	}
}
