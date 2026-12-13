package me.whereareiam.yui.assistant.chat;

import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.model.Situation;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.parley.Parley;
import me.whereareiam.parley.feature.trigger.conditia.TriggerParts;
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
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import me.whereareiam.yui.assistant.type.AgentMode;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Mentions;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.SelfUser;
import net.dv8tion.jda.api.entities.User;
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
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class AddressingTest {
	private static final long YUI = 1L;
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
	void aHelpAgent_AnswersAForumPostAndItsAskersFollowUpsOnly() {
		RunningAgent helper = agent(AgentMode.HELP, heard -> false);
		MessageChannelUnion post = thread(500L, "100", ANN);

		Optional<Addressing.Address> starter = addressing.of(message(500L, post, ANN, "Build fails", false), List.of(helper), null).join();

		assertEquals(ChatScope.thread("500"), starter.orElseThrow().getScope());
		assertTrue(addressing.of(message(501L, post, ANN, "Here is the log", false), List.of(helper), null).join().isPresent());
		assertTrue(addressing.of(message(502L, post, BOB, "Same here", false), List.of(helper), null).join().isEmpty());
	}

	@Test
	void aChatAgent_AnswersWhenTriggeredAndThenListensForAWhile() {
		RunningAgent chatty = agent(AgentMode.CHAT, heard -> heard.getText().contains("yui"));
		MessageChannelUnion general = text("100");

		Optional<Addressing.Address> named = addressing.of(message(10L, general, ANN, "hey yui", false), List.of(chatty), null).join();
		Message question = message(11L, general, BOB, "what do you think", false);
		Optional<Addressing.Address> after = addressing.of(question, List.of(chatty), null).join();
		clock.add(Duration.ofMinutes(4));
		Optional<Addressing.Address> later = addressing.of(message(12L, general, BOB, "anyone?", false), List.of(chatty), null).join();

		assertFalse(named.orElseThrow().isListening());
		assertTrue(after.orElseThrow().isListening());
		assertTrue(later.isEmpty());
	}

	@Test
	void theTriggers_HearTheMentionAndTheChannelsQuiet() {
		List<Heard> heard = new ArrayList<>();
		RunningAgent chatty = agent(AgentMode.CHAT, message -> heard.add(message) && message.isMention());

		Message mention = message(10L, text("100"), ANN, "@Yui hi", true);
		assertTrue(addressing.of(mention, List.of(chatty), Duration.ofMinutes(9)).join().isPresent());
		assertTrue(addressing.of(message(11L, text("999"), ANN, "@Yui hi", true), List.of(chatty), null).join().isEmpty());
		assertEquals(List.of(new Heard("@Yui hi", true, false, Duration.ofMinutes(9))), heard);
	}

	private RunningAgent agent(AgentMode mode, Predicate<Heard> triggers) {
		AgentEntry entry = new AgentEntry();
		entry.setMode(mode);
		entry.setChannels(List.of(ChannelRef.of("100")));
		entry.setChain("smart");
		DeferredPlace place = mock(DeferredPlace.class);
		when(place.check(any())).thenAnswer(call -> CompletableFuture.completedFuture(
				triggers.test(call.<Situation>getArgument(0).get(TriggerParts.HEARD))
						? new Verdict.Passed()
						: new Verdict.Failed("triggers", "test", List.of(), Optional.empty(), Map.of())));

		Parley parley = Parley.of(new ParleySettings(List.of(), List.of(), HealthSettings.defaults()), List.of(), clock);
		AgentSettings settings = AgentSettings.builder().name("yui").chain("smart").instructions("").build();

		AgentParts parts = new AgentParts(parley, settings, new MemoryTranscript(), List.of());

		return new RunningAgent(mode.name().toLowerCase(), entry, parts, null, mode == AgentMode.CHAT ? place : null, List.of());
	}

	private static MessageChannelUnion text(String id) {
		MessageChannelUnion channel = mock(MessageChannelUnion.class);
		when(channel.getId()).thenReturn(id);
		when(channel.getIdLong()).thenReturn(Long.parseLong(id));

		return channel;
	}

	private static MessageChannelUnion thread(long id, String parent, long owner) {
		IThreadContainerUnion forum = mock(IThreadContainerUnion.class);
		when(forum.getId()).thenReturn(parent);
		when(forum.getIdLong()).thenReturn(Long.parseLong(parent));
		MessageChannelUnion channel = mock(MessageChannelUnion.class, withSettings().extraInterfaces(ThreadChannel.class));
		ThreadChannel thread = (ThreadChannel) channel;
		when(channel.getId()).thenReturn(String.valueOf(id));
		when(channel.getIdLong()).thenReturn(id);
		when(thread.getIdLong()).thenReturn(id);
		when(thread.getOwnerIdLong()).thenReturn(owner);
		when(thread.getParentChannel()).thenReturn(forum);

		return channel;
	}

	private Message message(long id, MessageChannelUnion channel, long author, String text, boolean mentionsYui) {
		JDA jda = mock(JDA.class);
		SelfUser self = mock(SelfUser.class);
		when(self.getIdLong()).thenReturn(YUI);
		when(jda.getSelfUser()).thenReturn(self);
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(author);
		when(user.getId()).thenReturn(String.valueOf(author));
		if (author != 77L) fluctlights.put(Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build());
		Mentions mentions = mock(Mentions.class);
		when(mentions.getUsers()).thenReturn(mentionsYui ? List.<User>of(self) : List.of());

		Message message = mock(Message.class);
		when(message.getIdLong()).thenReturn(id);
		when(message.getJDA()).thenReturn(jda);
		when(message.getAuthor()).thenReturn(user);
		when(message.getMentions()).thenReturn(mentions);
		when(message.getContentRaw()).thenReturn(text);
		when(message.getChannel()).thenReturn(channel);

		return message;
	}
}
