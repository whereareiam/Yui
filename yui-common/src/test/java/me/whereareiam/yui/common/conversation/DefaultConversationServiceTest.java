package me.whereareiam.yui.common.conversation;

import me.whereareiam.conditia.model.Node;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.RecordingChannelAccess;
import me.whereareiam.yui.api.authority.type.AccessChange;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.conversation.ChannelConversation;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.conversation.ThreadConversation;
import me.whereareiam.yui.api.conversation.VoiceConversation;
import me.whereareiam.yui.api.conversation.config.ChannelOptions;
import me.whereareiam.yui.api.conversation.config.ClosingTexts;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.conversation.config.VoiceOptions;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.prompt.AnswererCheck;
import me.whereareiam.yui.api.deadline.prompt.Answerers;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.exception.ConversationRefusedException;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence.Stored;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.closing.ConversationDeadlineActions;
import me.whereareiam.yui.common.conversation.open.ConversationOpener;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Conversations with parts and over a restart: each open opens a new one within the limits, counted people are held to
 * them, people come and go and the conversation closes once nobody it is for is left; a purpose takes up what it kept,
 * one whose channel is gone is forgotten, and those nobody takes up are closed.
 */
class DefaultConversationServiceTest {
	private static final long MARA = 7L;
	private static final long KAI = 8L;
	private static final long INNA = 9L;
	private static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");
	private static final ConversationPart OPENER = ConversationPart.builder("opener").counted(true).transcript(true).build();
	private static final ConversationPart HELPER = ConversationPart.builder("helper").build();

	private final Opener opener = new Opener(ConversationType.THREAD);
	private final Opener voices = new Opener(ConversationType.VOICE);
	private final Opener channels = new Opener(ConversationType.CHANNEL);
	private ConversationTestbed testbed;
	private ConversationTestbed.Kept kept;
	private DefaultConversationService conversations;

	@BeforeEach
	void setUp() {
		testbed = new ConversationTestbed(Clock.fixed(NOON, ZoneOffset.UTC), opener, voices, channels);
		testbed.getSettings().getDefaults().getLimit().setOpen(2);
		testbed.getSettings().getDefaults().getLimit().setCooldown(null);
		testbed.getSettings().getDefaults().setVia(List.of(ConversationType.THREAD));
		kept = testbed.getKept();
		conversations = testbed.getConversations();
	}

	@Test
	void everyOpenOpensANewConversationUntilTheLimit() {
		Conversation first = open(Map.of(MARA, OPENER));
		Conversation second = open(Map.of(MARA, OPENER));

		assertFalse(first == second);
		assertEquals(2, opener.opened);
		CompletionException refused = assertThrows(CompletionException.class, () -> open(Map.of(MARA, OPENER)));
		assertEquals(ConversationRefusedException.Reason.LIMIT,
				assertInstanceOf(ConversationRefusedException.class, refused.getCause()).getReason());
	}

	@Test
	void onlyCountedPeopleAreHeldToTheLimitAndFound() {
		open(Map.of(MARA, OPENER, INNA, HELPER));
		open(Map.of(KAI, OPENER, INNA, HELPER));

		assertTrue(open(Map.of(MARA, OPENER, INNA, HELPER)).isOpen());
		assertTrue(conversations.find(INNA, "tickets").isEmpty());
		assertTrue(conversations.find(MARA, "tickets").isPresent());
	}

	@Test
	void aConversationNeedsSomeoneItIsFor() {
		CompletionException failed = assertThrows(CompletionException.class, () -> open(Map.of(INNA, HELPER)));

		assertInstanceOf(IllegalArgumentException.class, failed.getCause());
	}

	@Test
	void peopleAddedAndRemovedAreKeptAndTheLastCountedOneLeavingClosesIt() {
		Conversation ticket = open(Map.of(MARA, OPENER));

		ticket.add(KAI, OPENER).join();
		ticket.add(INNA, HELPER).join();
		assertEquals(Map.of(MARA, OPENER, KAI, OPENER, INNA, HELPER), ticket.getPeople());
		assertEquals(List.of(KAI, INNA), opener.admitted);
		assertEquals(Map.of(MARA, OPENER, KAI, OPENER, INNA, HELPER), kept.last().getPeople());

		ticket.remove(MARA).join();
		ticket.remove(KAI).join();

		assertFalse(ticket.isOpen());
		assertTrue(opener.closed);
	}

	@Test
	void addingACountedPersonHoldsThemToTheLimit() {
		open(Map.of(KAI, OPENER));
		open(Map.of(KAI, OPENER));
		Conversation ticket = open(Map.of(MARA, OPENER));

		CompletionException refused = assertThrows(CompletionException.class, () -> ticket.add(KAI, OPENER).join());

		assertInstanceOf(ConversationRefusedException.class, refused.getCause());
		ticket.add(KAI, HELPER).join();
		assertEquals(HELPER, ticket.partOf(KAI).orElseThrow());
	}

	@Test
	void aPausedClosingIsKept() {
		Conversation ticket = open(Map.of(MARA, OPENER));

		ticket.pauseClosing();

		assertTrue(ticket.isClosingPaused());
		assertTrue(kept.last().isClosingPaused());
		ticket.resumeClosing();
		assertFalse(kept.last().isClosingPaused());
	}

	@Test
	void aPurposeTakesUpWhatItKeptWithTheirParts() {
		kept.getStored().add(new Stored(100L, "tickets", ConversationType.THREAD, Map.of(MARA, OPENER, INNA, HELPER), true, NOON));
		kept.getStored().add(new Stored(101L, "onboarding", ConversationType.THREAD, Map.of(KAI, ConversationPart.MEMBER), false, NOON));
		testbed.getLedger().load();

		List<Conversation> taken = conversations.resume("tickets", stored -> ConversationOptions.none()).join();

		assertEquals(1, taken.size());
		assertEquals(Map.of(MARA, OPENER, INNA, HELPER), taken.getFirst().getPeople());
		assertTrue(taken.getFirst().isClosingPaused());
		assertEquals(0, opener.opened);
		assertTrue(conversations.findByChannel(100L).isPresent());
	}

	@Test
	void aKeptConversationWhoseChannelIsGoneIsForgotten() {
		kept.getStored().add(new Stored(100L, "tickets", ConversationType.THREAD, Map.of(MARA, OPENER), false, NOON));
		opener.gone = true;
		testbed.getLedger().load();

		assertTrue(conversations.resume("tickets", stored -> ConversationOptions.none()).join().isEmpty());
		assertEquals(List.of(100L), kept.getRemoved());
	}

	@Test
	void theKeptConversationsNobodyTookUpAreClosed() {
		kept.getStored().add(new Stored(100L, "onboarding", ConversationType.THREAD, Map.of(MARA, ConversationPart.MEMBER), false, NOON));
		testbed.getLedger().load();

		conversations.closeUnclaimed().join();

		assertTrue(opener.closed);
		assertEquals(List.of(100L), kept.getRemoved());
	}

	@Test
	void anOpenConversationWaitsOnItsIdleAndLifetimePromptsWithTheWarningBeforeEach() {
		Conversation ticket = open(Map.of(MARA, OPENER));
		long channel = ticket.getChannel().getIdLong();

		Prompt idle = testbed.getPrompts().find("conversation.idle:" + channel).orElseThrow();
		assertEquals(NOON.plus(Duration.ofMinutes(15)), idle.getDueAt());
		assertEquals("conversation.idle", idle.getDefaultAction());
		assertEquals(NOON.plus(Duration.ofMinutes(15)).minusSeconds(30), idle.getQuestion().getAsksAt());
		assertEquals("conversation.keep-open", idle.getQuestion().getAnswers().getFirst().getAction());

		Prompt lifetime = testbed.getPrompts().find("conversation.open-too-long:" + channel).orElseThrow();
		assertEquals(NOON.plus(Duration.ofHours(2)), lifetime.getDueAt());
		assertEquals("conversation.open-too-long", lifetime.getDefaultAction());
	}

	@Test
	void keepOpenIsForThePeopleInTheConversationWhenTheyPress() {
		Conversation ticket = open(Map.of(MARA, OPENER, KAI, HELPER));
		Prompt idle = testbed.getPrompts().find("conversation.idle:" + ticket.getChannel().getIdLong()).orElseThrow();
		AnswererCheck members = new ConversationDeadlineActions().conversationMembers(testbed.getClosing());

		assertEquals(Answerers.check(members.getId()), idle.getQuestion().getAnswerers());
		assertTrue(members.allows(idle, MARA));
		assertTrue(members.allows(idle, KAI));
		assertFalse(members.allows(idle, INNA));

		ticket.remove(KAI).join();
		assertFalse(members.allows(idle, KAI));
	}

	@Test
	void remindersComeAtTheirTimesAndNameWhenItCloses() {
		testbed.getSettings().getDefaults().getClose().setRemind(List.of(me.whereareiam.yui.api.model.type.Duration.parse("5m")));
		Conversation ticket = open(Map.of(MARA, OPENER));

		Prompt idle = testbed.getPrompts().find("conversation.idle:" + ticket.getChannel().getIdLong()).orElseThrow();
		assertEquals(List.of(NOON.plus(Duration.ofMinutes(5))), idle.getReminders().stream().map(Prompt.Reminder::getAt).toList());
	}

	@Test
	void theTextsAPurposeBringsAreReadAndThoseItLeavesOutAreYuisOwn() {
		testbed.getSettings().getDefaults().getClose().setRemind(List.of(me.whereareiam.yui.api.model.type.Duration.parse("5m")));
		ClosingTexts quiz = new ClosingTexts() {
			@Override
			public ClosingTexts.Text reminder(long reader, Instant closes, boolean last) {
				return new ClosingTexts.Text("Quiz", last ? "last" : "not last");
			}
		};
		ConversationOptions options = ConversationOptions.builder().texts(new ConversationOptions.Texts(null, null, quiz)).build();
		Conversation ticket = conversations.open("quiz", Map.of(MARA, OPENER), options).join();

		Prompt idle = testbed.getPrompts().find("conversation.idle:" + ticket.getChannel().getIdLong()).orElseThrow();
		assertEquals(List.of(new Prompt.Reminder(NOON.plus(Duration.ofMinutes(5)), "Quiz", "last")), idle.getReminders());
		assertEquals("conversations.close.title", idle.getQuestion().getTitle());
	}

	@Test
	void aPausedConversationWaitsOnNothingAndACloseCallsEverythingOff() {
		Conversation ticket = open(Map.of(MARA, OPENER));
		long channel = ticket.getChannel().getIdLong();

		ticket.closeIfQuiet(Duration.ofMinutes(1));
		Deadline quiet = testbed.getDeadlines().find("conversation.quiet:" + channel).orElseThrow();
		assertEquals(NOON.plus(Duration.ofMinutes(1)), quiet.getDueAt());

		ticket.pauseClosing();
		assertFalse(testbed.getPrompts().isAsked("conversation.idle:" + channel));
		assertFalse(testbed.getPrompts().isAsked("conversation.open-too-long:" + channel));

		conversations.close(ticket).join();
		assertTrue(testbed.getDeadlines().all().isEmpty());
	}

	@Test
	void aVoiceConversationIsKeptThroughAuthorityAsItsCodeChangesIt() {
		AccessEntry everyone = new AccessEntry(AccessLevel.VOICE, Requirements.none(), null, null);
		ConversationOptions options = voice(VoiceOptions.builder().access(List.of(everyone)).build());
		Conversation conversation = conversations.open("rooms", Map.of(MARA, OPENER), options).join();
		VoiceConversation room = assertInstanceOf(VoiceConversation.class, conversation);
		long channel = room.getChannel().getIdLong();

		RecordingChannelAccess.Keep opened = testbed.getChannelAccess().of(channel).orElseThrow();
		assertEquals("yui:conversations.rooms." + channel, opened.getPath());
		assertEquals(AccessChange.CHOSEN, opened.getChange());
		assertEquals(List.of(everyone), opened.getEntries().subList(1, 2));
		assertEquals(AccessLevel.VOICE, opened.getEntries().getFirst().getLevel());
		assertEquals(List.of("7"), users(opened.getEntries().getFirst()));

		room.add(INNA, HELPER).join();
		assertEquals(List.of("7", "9"), users(testbed.getChannelAccess().of(channel).orElseThrow().getEntries().getFirst()));
		room.access(List.of()).join();

		RecordingChannelAccess.Keep locked = testbed.getChannelAccess().of(channel).orElseThrow();
		assertEquals(1, locked.getEntries().size());
		assertEquals(List.of(), room.getAccess());
	}

	@Test
	void aChannelConversationLetsItsPeopleWriteAndTakesItsOwnGroupsEntries() {
		AccessEntry readers = new AccessEntry(AccessLevel.READ, Requirements.none(), null, null);
		ConversationOptions options = ConversationOptions.builder()
				.via(List.of(ConversationType.CHANNEL))
				.channel(ChannelOptions.builder().access(List.of(readers)).build())
				.voice(VoiceOptions.builder().access(List.of()).build())
				.build();

		Conversation conversation = conversations.open("tickets", Map.of(MARA, OPENER), options).join();
		ChannelConversation ticket = assertInstanceOf(ChannelConversation.class, conversation);

		List<AccessEntry> entries = testbed.getChannelAccess().of(ticket.getChannel().getIdLong()).orElseThrow().getEntries();
		assertEquals(AccessLevel.WRITE, entries.getFirst().getLevel());
		assertEquals(List.of(readers), ticket.getAccess());
	}

	@Test
	void aVoiceConversationTakenUpIsKeptAgainAsACheckedChange() {
		kept.getStored().add(new Stored(100L, "rooms", ConversationType.VOICE, Map.of(MARA, OPENER), false, NOON));
		testbed.getLedger().load();

		conversations.resume("rooms", stored -> ConversationOptions.none()).join();

		assertEquals(AccessChange.CHECKED, testbed.getChannelAccess().of(100L).orElseThrow().getChange());
	}

	@Test
	void aThreadIsAThreadConversationAndNotKeptThroughAuthority() {
		assertInstanceOf(ThreadConversation.class, open(Map.of(MARA, OPENER)));
		assertTrue(testbed.getChannelAccess().keeps().isEmpty());
	}

	@Test
	void aMemberLimitOutOfRangeOpensNothing() {
		CompletionException refused = assertThrows(CompletionException.class,
				() -> conversations.open("rooms", Map.of(MARA, OPENER), voice(VoiceOptions.builder().limit(100).build())).join());

		assertInstanceOf(IllegalArgumentException.class, refused.getCause());
		assertEquals(0, voices.opened);
	}

	// The user ids of an entry's "- user: [...]".
	private static List<String> users(AccessEntry entry) {
		Node.Mapping line = (Node.Mapping) entry.getRequires().getConditions().items().getFirst();
		Node.Sequence users = (Node.Sequence) line.entries().get("user");

		return users.items().stream().map(user -> ((Node.Scalar) user).text()).toList();
	}

	private static ConversationOptions voice(VoiceOptions voice) {
		return ConversationOptions.builder().via(List.of(ConversationType.VOICE)).voice(voice).build();
	}

	private Conversation open(Map<Long, ConversationPart> people) {
		return conversations.open("tickets", people, ConversationOptions.none()).join();
	}

	// Opens and takes up conversations of its type without Discord; a kept one is gone when the test says so.
	private static final class Opener implements ConversationOpener {
		private final ConversationType type;
		private final List<Long> admitted = new ArrayList<>();
		private boolean gone;
		private boolean closed;
		private int opened;
		private long channels = 100L;

		private Opener(ConversationType type) {
			this.type = type;
		}

		@Override
		public ConversationType type() {
			return type;
		}

		@Override
		public CompletableFuture<ConversationVenue> open(String purpose, Map<Long, ConversationPart> people, ConversationSetup setup) {
			opened++;

			return CompletableFuture.completedFuture(venue(channels++));
		}

		@Override
		public CompletableFuture<ConversationVenue> adopt(Stored stored, ConversationSetup setup) {
			if (gone) return CompletableFuture.failedFuture(new IllegalStateException("gone"));

			return CompletableFuture.completedFuture(venue(stored.getChannel()));
		}

		private ConversationVenue venue(long id) {
			MessageChannel channel = mock(MessageChannel.class);
			when(channel.getIdLong()).thenReturn(id);

			return new ConversationVenue(channel, type,
					user -> {
						admitted.add(user);
						return CompletableFuture.completedFuture(null);
					},
					user -> CompletableFuture.completedFuture(null),
					() -> {
						closed = true;
						return CompletableFuture.completedFuture(null);
					});
		}
	}
}
