package me.whereareiam.yui.assistant.tool;

import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.parley.model.feature.Tool;
import me.whereareiam.parley.testing.TestArguments;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.entities.emoji.RichCustomEmoji;
import net.dv8tion.jda.api.exceptions.InsufficientPermissionException;
import net.dv8tion.jda.api.requests.RestAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReactionFeatureTest {
	private static final Exchange EXCHANGE = new Exchange("1", ChatScope.channel("1"), new Speaker("1", "Ann"), "nice one");

	private final Message message = mock(Message.class);
	private final Guild guild = mock(Guild.class);
	private final ReactionFeature reactions = new ReactionFeature(message);

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		when(message.addReaction(any())).thenReturn(mock(RestAction.class));
		when(message.isFromGuild()).thenReturn(true);
		when(message.getGuild()).thenReturn(guild);
	}

	@Test
	void aUnicodeEmoji_IsAddedToTheMessageAnswered() {
		assertEquals("Reacted with 👍. " + ReactionFeature.UNPOSTED, react("👍"));

		verify(message).addReaction(Emoji.fromUnicode("👍"));
		assertTrue(reactions.reacted());
	}

	@Test
	void anEmojiOfTheServer_IsFoundByItsName() {
		RichCustomEmoji wave = mock(RichCustomEmoji.class);
		when(guild.getEmojisByName("yui_wave", true)).thenReturn(List.of(wave));

		assertEquals("Reacted with :yui_wave:. " + ReactionFeature.UNPOSTED, react(":yui_wave:"));

		verify(message).addReaction(wave);
	}

	@Test
	void anUnknownEmoji_IsRefusedAndNothingIsAdded() {
		when(guild.getEmojisByName("nope", true)).thenReturn(List.of());

		assertEquals("There is no emoji nope here; nothing was added.", react("nope"));
		assertEquals("There is no emoji :) here; nothing was added.", react(":)"));

		verify(message, never()).addReaction(any());
		assertFalse(reactions.reacted());
	}

	@Test
	void aMissingPermission_IsToldToTheModel() {
		InsufficientPermissionException missing = new InsufficientPermissionException(guild, Permission.MESSAGE_ADD_REACTION);
		when(message.addReaction(any())).thenThrow(missing);

		assertEquals("You may not add reactions in this channel; nothing was added.", react("👍"));
		assertFalse(reactions.reacted());
	}

	@Test
	void anAnswer_AddsAtMostTwoReactions() {
		react("👍");
		react("🎉");

		assertEquals("You already reacted 2 times to this message; no more.", react("❤️"));
		verify(message, times(2)).addReaction(any());
	}

	private String react(String emoji) {
		Tool tool = reactions.contribute(EXCHANGE).getTools().getFirst();

		return tool.getAction().run(new TestArguments(Map.of("emoji", emoji)));
	}
}
