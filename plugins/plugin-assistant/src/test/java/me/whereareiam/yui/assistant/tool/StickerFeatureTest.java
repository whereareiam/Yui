package me.whereareiam.yui.assistant.tool;

import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.parley.model.feature.Tool;
import me.whereareiam.parley.testing.TestArguments;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.SelfMember;
import net.dv8tion.jda.api.entities.channel.unions.GuildMessageChannelUnion;
import net.dv8tion.jda.api.entities.sticker.GuildSticker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StickerFeatureTest {
	private static final Exchange EXCHANGE = new Exchange("1", ChatScope.channel("1"), new Speaker("1", "Ann"), "you're silly");

	private final Message message = mock(Message.class);
	private final SelfMember self = mock(SelfMember.class);
	private final GuildMessageChannelUnion channel = mock(GuildMessageChannelUnion.class);
	private final GuildSticker baka = sticker("Baka", "Yui pouting", Set.of("😤"));

	@BeforeEach
	void setUp() {
		Guild guild = mock(Guild.class);
		GuildSticker hug = sticker("Hug", null, Set.of());
		when(guild.getStickers()).thenReturn(List.of(baka, hug));
		when(guild.getSelfMember()).thenReturn(self);
		when(self.hasPermission(channel, Permission.MESSAGE_SEND)).thenReturn(true);
		when(message.isFromGuild()).thenReturn(true);
		when(message.getGuild()).thenReturn(guild);
		when(message.getGuildChannel()).thenReturn(channel);
	}

	@Test
	void theTool_ListsTheStickersWithTheirDescriptionsAndEmojis() {
		String description = tool(new StickerFeature(message)).getSpecification().description();

		assertTrue(description.endsWith("The stickers: Baka, Yui pouting, 😤; Hug."), description);
	}

	@Test
	void aStickerByName_GoesWithTheAnswer_AndOnlyOne() {
		StickerFeature stickers = new StickerFeature(message);

		assertEquals("The sticker Baka goes with your answer. " + ReactionFeature.UNPOSTED, choose(stickers, "baka"));
		assertEquals("You already chose Baka; one sticker per answer.", choose(stickers, "Hug"));
		assertEquals(Optional.of(baka), stickers.chosen());
	}

	@Test
	void anUnknownSticker_IsToldToTheModel() {
		StickerFeature stickers = new StickerFeature(message);

		assertEquals("There is no sticker Smug here.", choose(stickers, "Smug"));
		assertEquals(Optional.empty(), stickers.chosen());
	}

	@Test
	void aMissingPermission_IsToldToTheModel() {
		when(self.hasPermission(channel, Permission.MESSAGE_SEND)).thenReturn(false);
		StickerFeature stickers = new StickerFeature(message);

		assertEquals("You may not send messages in this channel, so no sticker either.", choose(stickers, "Baka"));
		assertEquals(Optional.empty(), stickers.chosen());
	}

	private static String choose(StickerFeature stickers, String name) {
		return tool(stickers).getAction().run(new TestArguments(Map.of("name", name)));
	}

	private static Tool tool(StickerFeature stickers) {
		return stickers.contribute(EXCHANGE).getTools().getFirst();
	}

	private static GuildSticker sticker(String name, String description, Set<String> tags) {
		GuildSticker sticker = mock(GuildSticker.class);
		when(sticker.getName()).thenReturn(name);
		when(sticker.getDescription()).thenReturn(description);
		when(sticker.getTags()).thenReturn(tags);
		when(sticker.isAvailable()).thenReturn(true);

		return sticker;
	}
}
