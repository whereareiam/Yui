package me.whereareiam.yui.common.conversation;

import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.config.template.ConversationsTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ConversationSetupTest {
	private Conversations config;

	@BeforeEach
	void setUp() {
		config = new ConversationsTemplate().supply(new Conversations());
		config.getTypes().getThread().setParent(ChannelRef.of("789"));
	}

	@Test
	void of_WithoutOptions_TakesTheDefaults() {
		ConversationSetup setup = ConversationSetup.of(config, ConversationOptions.none(), 1);

		assertEquals(List.of(ConversationType.DIRECT, ConversationType.THREAD, ConversationType.CHANNEL), setup.getVia());
		assertEquals(ChannelRef.of("789"), setup.getParent());
		assertSame(config.getDefaults().getClose(), setup.getClose());
	}

	@Test
	void of_SeveralMembers_NeverTriesADirectMessage() {
		ConversationSetup setup = ConversationSetup.of(config, ConversationOptions.none(), 2);

		assertEquals(List.of(ConversationType.THREAD, ConversationType.CHANNEL), setup.getVia());
	}

	@Test
	void of_LeavesOutTypesTheServerDoesNotAllow() {
		config.getTypes().getChannel().setEnabled(false);

		ConversationOptions options = ConversationOptions.builder().via(List.of(ConversationType.CHANNEL, ConversationType.THREAD)).build();

		assertEquals(List.of(ConversationType.THREAD), ConversationSetup.of(config, options, 1).getVia());
	}

	@Test
	void of_OptionsReplaceWhatTheyName() {
		Conversations.Close close = new Conversations.Close();
		close.setIdle(Duration.parse("5m"));

		ConversationOptions options = ConversationOptions.builder().parent(ChannelRef.of("456")).close(close).mention(false).build();
		ConversationSetup setup = ConversationSetup.of(config, options, 1);

		assertEquals(ChannelRef.of("456"), setup.getParent());
		assertSame(close, setup.getClose());
		assertEquals(false, setup.isMention());
		assertSame(config.getDefaults().getLimit(), setup.getLimit());
	}
}
