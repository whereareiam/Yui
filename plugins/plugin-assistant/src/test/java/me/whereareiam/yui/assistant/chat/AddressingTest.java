package me.whereareiam.yui.assistant.chat;

import me.whereareiam.parley.Parley;
import me.whereareiam.parley.feature.trigger.model.Heard;
import me.whereareiam.parley.model.AgentSettings;
import me.whereareiam.parley.model.ParleySettings;
import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.provider.HealthSettings;
import me.whereareiam.parley.testing.MemoryTranscript;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.assistant.agent.AgentParts;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.type.AgentMode;
import me.whereareiam.yui.assistant.type.Attention;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.unions.IThreadContainerUnion;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.threeten.extra.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class AddressingTest {
	private static final long ANN = 2L;
	private static final long BOB = 3L;

	private MutableClock clock;
	private InMemoryFluctlightService fluctlights;
	private Addressing addressing;

	@BeforeEach
	void setUp() {
		clock = MutableClock.of(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC);
		fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
		addressing = new Addressing(clock, new DefaultRequirementChecks(new FixedHomeGuild(null), fluctlights), MappedAtlas.empty());
	}

	@Test
	void aChannel_IsQuietSinceItsLastMessage() {
		assertNull(addressing.spoke(100L));
		clock.add(Duration.ofMinutes(5));

		assertEquals(Duration.ofMinutes(5), addressing.spoke(100L));
	}

	@Test
	void aHelpAgent_AnswersItsTriggersAndOverhearsEveryOtherMessageOfItsChannels() {
		RunningAgent helper = agent(AgentMode.HELP, Heard::isMention);
		MessageChannelUnion post = thread(500L, "100");

		Optional<Addressing.Address> starter = addressing.of(message(500L, post, ANN, "Build fails", false), List.of(helper), null).join();
		Optional<Addressing.Address> named = addressing.of(message(501L, post, BOB, "@Yui same here", true), List.of(helper), null).join();
		Optional<Addressing.Address> aside = addressing.of(message(502L, post, BOB, "Try again", false), List.of(helper), null).join();

		assertEquals(ChatScope.thread("500"), starter.orElseThrow().getScope());
		assertEquals(Attention.OVERHEARD, starter.orElseThrow().getAttention());
		assertEquals(Attention.ADDRESSED, named.orElseThrow().getAttention());
		assertEquals(Attention.OVERHEARD, aside.orElseThrow().getAttention());
	}

	@Test
	void aHelpAgent_HearsNothingOutsideItsChannels() {
		RunningAgent helper = agent(AgentMode.HELP, Heard::isMention);

		assertTrue(addressing.of(message(10L, ChatMessages.text("999"), ANN, "@Yui help", true), List.of(helper), null).join().isEmpty());
	}

	@Test
	void aChatAgent_AnswersWhenTriggeredAndThenListensForAWhile() {
		RunningAgent chatty = agent(AgentMode.CHAT, heard -> heard.getText().contains("yui"));
		MessageChannelUnion general = ChatMessages.text("100");

		Optional<Addressing.Address> named = addressing.of(message(10L, general, ANN, "hey yui", false), List.of(chatty), null).join();
		Message question = message(11L, general, BOB, "what do you think", false);
		Optional<Addressing.Address> after = addressing.of(question, List.of(chatty), null).join();
		clock.add(Duration.ofMinutes(4));
		Optional<Addressing.Address> later = addressing.of(message(12L, general, BOB, "anyone?", false), List.of(chatty), null).join();

		assertEquals(Attention.ADDRESSED, named.orElseThrow().getAttention());
		assertEquals(Attention.OVERHEARD, after.orElseThrow().getAttention());
		assertTrue(later.isEmpty());
	}

	@Test
	void theTriggers_HearTheMentionAndTheChannelsQuiet() {
		List<Heard> heard = new ArrayList<>();
		RunningAgent chatty = agent(AgentMode.CHAT, message -> heard.add(message) && message.isMention());

		Message mention = message(10L, ChatMessages.text("100"), ANN, "@Yui hi", true);
		assertTrue(addressing.of(mention, List.of(chatty), Duration.ofMinutes(9)).join().isPresent());
		assertTrue(addressing.of(message(11L, ChatMessages.text("999"), ANN, "@Yui hi", true), List.of(chatty), null).join().isEmpty());
		assertEquals(List.of(new Heard("@Yui hi", true, false, Duration.ofMinutes(9))), heard);
	}

	@Test
	void aMessageNamingAnAgent_ReachesItWithoutAddressingIt() {
		RunningAgent chatty = agent(AgentMode.CHAT, Heard::isMention, heard -> heard.getText().contains("yui"));
		MessageChannelUnion general = ChatMessages.text("100");

		Optional<Addressing.Address> silent = addressing.of(message(9L, general, ANN, "hello all", false), List.of(chatty), null).join();
		Optional<Addressing.Address> named = addressing.of(message(10L, general, ANN, "yui is new", false), List.of(chatty), null).join();
		Optional<Addressing.Address> both = addressing.of(message(11L, general, ANN, "@Yui hi yui", true), List.of(chatty), null).join();
		Optional<Addressing.Address> after = addressing.of(message(12L, general, BOB, "is she?", false), List.of(chatty), null).join();

		assertTrue(silent.isEmpty());
		assertEquals(Attention.NAMED, named.orElseThrow().getAttention());
		assertEquals(Attention.ADDRESSED, both.orElseThrow().getAttention());
		assertEquals(Attention.OVERHEARD, after.orElseThrow().getAttention());
	}

	private RunningAgent agent(AgentMode mode, Predicate<Heard> triggers) {
		return agent(mode, triggers, heard -> false);
	}

	private RunningAgent agent(AgentMode mode, Predicate<Heard> triggers, Predicate<Heard> considers) {
		AgentEntry entry = new AgentEntry();
		entry.setMode(mode);
		entry.setChannels(List.of(ChannelRef.of("100")));
		entry.setChain("smart");

		Parley parley = Parley.of(new ParleySettings(List.of(), List.of(), List.of(), HealthSettings.defaults()), List.of(), clock);
		AgentSettings settings = AgentSettings.builder().name("yui").chain("smart").instructions("").build();

		AgentParts parts = new AgentParts(parley, settings, new MemoryTranscript(), List.of());
		return new RunningAgent(mode.name().toLowerCase(), entry, parts, null, null, ChatMessages.triggers(triggers),
				ChatMessages.triggers(considers), List.of());
	}

	private static MessageChannelUnion thread(long id, String parent) {
		IThreadContainerUnion forum = mock(IThreadContainerUnion.class);
		when(forum.getId()).thenReturn(parent);
		when(forum.getIdLong()).thenReturn(Long.parseLong(parent));
		MessageChannelUnion channel = mock(MessageChannelUnion.class, withSettings().extraInterfaces(ThreadChannel.class));
		ThreadChannel thread = (ThreadChannel) channel;
		when(channel.getId()).thenReturn(String.valueOf(id));
		when(channel.getIdLong()).thenReturn(id);
		when(thread.getIdLong()).thenReturn(id);
		when(thread.getParentChannel()).thenReturn(forum);

		return channel;
	}

	private Message message(long id, MessageChannelUnion channel, long author, String text, boolean mentionsYui) {
		Message message = ChatMessages.message(id, channel, author, text, mentionsYui);
		fluctlights.put(Fluctlight.builder().user(message.getAuthor()).primaryLanguage(DiscordLocale.ENGLISH_US).build());

		return message;
	}
}
