package me.whereareiam.yui.common.conversation;

import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.conversation.config.ThreadOptions;
import me.whereareiam.yui.api.conversation.config.VoiceOptions;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.config.ConversationsTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ConversationSetupTest {
	private static final AccessEntry EVERYONE = new AccessEntry(AccessLevel.VOICE, Requirements.none(), null, null);

	private Conversations config;

	@BeforeEach
	void setUp() {
		config = new ConversationsTemplate().supply(new Conversations());
		config.getDefaults().getThread().setParent(ChannelRef.of("789"));
	}

	@Test
	void of_WithoutOptions_TakesTheDefaults() {
		ConversationSetup setup = ConversationSetup.of(config, ConversationOptions.none(), 1);

		assertEquals(List.of(ConversationType.DIRECT, ConversationType.THREAD, ConversationType.CHANNEL), setup.getVia());
		assertEquals(ChannelRef.of("789"), setup.getPlacement().getThread().getParent());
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

		ThreadOptions thread = ThreadOptions.builder().parent(ChannelRef.of("456")).build();
		ConversationOptions options = ConversationOptions.builder().thread(thread).close(close).mention(false).build();
		ConversationSetup setup = ConversationSetup.of(config, options, 1);

		assertEquals(ChannelRef.of("456"), setup.getPlacement().getThread().getParent());
		assertSame(close, setup.getClose());
		assertEquals(false, setup.isMention());
		assertSame(config.getDefaults().getLimit(), setup.getLimit());
	}

	@Test
	void of_AVoiceConversationOnlyWhenNamedAndAllowed() {
		ConversationOptions options = ConversationOptions.builder().via(List.of(ConversationType.VOICE)).build();

		assertEquals(List.of(ConversationType.VOICE), ConversationSetup.of(config, options, 1).getVia());
		config.getTypes().getVoice().setEnabled(false);
		assertEquals(List.of(), ConversationSetup.of(config, options, 1).getVia());
	}

	@Test
	void of_ACallsGroupReplacesTheFilesFieldByField() {
		config.getDefaults().getVoice().setCategories(List.of(CategoryRef.of("rooms"), CategoryRef.of("overflow")));
		config.getDefaults().getVoice().setAccess(List.of(EVERYONE));
		config.getDefaults().getVoice().setLimit(10);
		VoiceOptions voice = VoiceOptions.builder().category(CategoryRef.of("vip")).limit(5).build();

		ConversationOptions options = ConversationOptions.builder().voice(voice).build();

		Conversations.Voice placed = ConversationSetup.of(config, options, 1).getPlacement().getVoice();

		assertEquals(List.of(CategoryRef.of("vip")), placed.getCategories());
		assertEquals(5, placed.getLimit());
		assertEquals(List.of(EVERYONE), placed.getAccess());
		assertEquals(Duration.parse("1m"), placed.getEmpty());
	}

	@Test
	void of_EachTypeTriedReadsItsOwnGroup() {
		config.getDefaults().getChannel().setCategories(List.of(CategoryRef.of("tickets")));
		ConversationOptions options = ConversationOptions.builder()
				.via(List.of(ConversationType.VOICE, ConversationType.CHANNEL, ConversationType.THREAD))
				.voice(VoiceOptions.builder().category(CategoryRef.of("rooms")).access(List.of()).build())
				.build();

		ConversationSetup.Placement placement = ConversationSetup.of(config, options, 2).getPlacement();

		assertEquals(List.of(CategoryRef.of("rooms")), placement.getVoice().getCategories());
		assertEquals(List.of(CategoryRef.of("tickets")), placement.getChannel().getCategories());
		assertEquals(ChannelRef.of("789"), placement.getThread().getParent());
	}
}
