package me.whereareiam.yui.common.conversation;

import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.conversation.VoiceConversation;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.event.conversation.ConversationVoiceJoinedEvent;
import me.whereareiam.yui.api.event.conversation.ConversationVoiceLeftEvent;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence.Stored;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.closing.ConversationDeadlineActions;
import me.whereareiam.yui.common.conversation.open.ConversationOpener;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.entities.channel.unions.AudioChannelUnion;
import net.dv8tion.jda.api.events.guild.voice.GuildVoiceUpdateEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.threeten.extra.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Members, not bots, coming into and going out of a voice conversation's channel are published and present in the order
 * they came, and nobody's part changes by it; a channel that stands empty closes the conversation after
 * {@code defaults.voice.empty}, counted from when it emptied, and anyone joining calls that off.
 */
class ConversationActivityTest {
	private static final long OWNER = 7L;
	private static final long GUEST = 8L;
	private static final long ROOM = 100L;
	private static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");
	private static final String NOBODY_PRESENT = "conversation.nobody-present:" + ROOM;

	private final VoiceChannel channel = mock(VoiceChannel.class);
	private final MutableClock clock = MutableClock.of(NOON, ZoneOffset.UTC);
	private ConversationTestbed testbed;
	private Conversation room;

	@BeforeEach
	void setUp() {
		when(channel.getIdLong()).thenReturn(ROOM);
		testbed = new ConversationTestbed(clock, new Opener());
		room = testbed.getConversations().open("rooms", List.of(OWNER),
				ConversationOptions.builder().via(List.of(ConversationType.VOICE)).build()).join();
		testbed.getPublished().clear();
	}

	@Test
	void aMemberJoiningAndLeavingIsPublishedWithoutChangingAnyPart() {
		testbed.getActivity().onGuildVoiceUpdate(update(GUEST, false, null, channel));
		testbed.getActivity().onGuildVoiceUpdate(update(OWNER, false, channel, null));

		ConversationVoiceJoinedEvent joined = assertInstanceOf(ConversationVoiceJoinedEvent.class, testbed.getPublished().get(0));
		ConversationVoiceLeftEvent left = assertInstanceOf(ConversationVoiceLeftEvent.class, testbed.getPublished().get(1));
		assertSame(room, joined.getConversation());
		assertEquals(GUEST, joined.getMember());
		assertEquals(OWNER, left.getMember());
		assertEquals(Map.of(OWNER, ConversationPart.MEMBER), room.getPeople());
	}

	@Test
	void whoIsPresent_IsInTheOrderTheyCame() {
		List<Member> inChannel = List.of(member(GUEST, false), member(OWNER, false));
		when(channel.getMembers()).thenReturn(inChannel);
		testbed.getActivity().onGuildVoiceUpdate(update(OWNER, false, null, channel));
		testbed.getActivity().onGuildVoiceUpdate(update(GUEST, false, null, channel));

		assertEquals(List.of(OWNER, GUEST), List.copyOf(((VoiceConversation) room).getPresent()));
	}

	@Test
	void botsAndOtherChannelsAreLeftOut() {
		VoiceChannel elsewhere = mock(VoiceChannel.class);
		when(elsewhere.getIdLong()).thenReturn(200L);

		testbed.getActivity().onGuildVoiceUpdate(update(GUEST, true, null, channel));
		testbed.getActivity().onGuildVoiceUpdate(update(GUEST, false, null, elsewhere));

		assertTrue(testbed.getPublished().isEmpty());
	}

	@Test
	void aRoomNobodyJoinedClosesAfterItsEmptyTimeAndNeverOnIdle() {
		Deadline empty = testbed.getDeadlines().find(NOBODY_PRESENT).orElseThrow();

		assertEquals(NOON.plus(Duration.ofMinutes(1)), empty.getDueAt());
		assertTrue(testbed.getPrompts().find("conversation.idle:" + ROOM).isEmpty());
		new ConversationDeadlineActions().conversationNobodyPresent(testbed.getClosing()).run(empty);
		assertFalse(room.isOpen());
		ConversationClosedEvent closed = assertInstanceOf(ConversationClosedEvent.class, testbed.getPublished().getLast());
		assertEquals(ConversationClosedEvent.Reason.NOBODY_PRESENT, closed.getReason());
	}

	@Test
	void joiningCallsTheEmptyCloseOffAndTheLastOneLeavingStartsItAgain() {
		Member guest = member(GUEST, false);
		when(channel.getMembers()).thenReturn(List.of(guest));
		testbed.getActivity().onGuildVoiceUpdate(update(GUEST, false, null, channel));
		assertTrue(testbed.getDeadlines().find(NOBODY_PRESENT).isEmpty());

		clock.add(Duration.ofMinutes(10));
		when(channel.getMembers()).thenReturn(List.of());
		testbed.getActivity().onGuildVoiceUpdate(update(GUEST, false, channel, null));

		assertEquals(NOON.plus(Duration.ofMinutes(11)), testbed.getDeadlines().find(NOBODY_PRESENT).orElseThrow().getDueAt());
	}

	@Test
	void aPausedRoomWaitsOnNothing() {
		room.pauseClosing();
		testbed.getActivity().onGuildVoiceUpdate(update(GUEST, false, channel, null));

		assertTrue(testbed.getDeadlines().find(NOBODY_PRESENT).isEmpty());
	}

	private static GuildVoiceUpdateEvent update(long id, boolean bot, VoiceChannel left, VoiceChannel joined) {
		Member member = member(id, bot);
		AudioChannelUnion from = union(left);
		AudioChannelUnion to = union(joined);
		GuildVoiceUpdateEvent event = mock(GuildVoiceUpdateEvent.class);
		when(event.getMember()).thenReturn(member);
		when(event.getChannelLeft()).thenReturn(from);
		when(event.getChannelJoined()).thenReturn(to);

		return event;
	}

	private static Member member(long id, boolean bot) {
		User user = mock(User.class);
		when(user.isBot()).thenReturn(bot);
		Member member = mock(Member.class);
		when(member.getUser()).thenReturn(user);
		when(member.getIdLong()).thenReturn(id);

		return member;
	}

	private static AudioChannelUnion union(VoiceChannel channel) {
		if (channel == null) return null;

		AudioChannelUnion union = mock(AudioChannelUnion.class);
		long id = channel.getIdLong();
		when(union.getIdLong()).thenReturn(id);

		return union;
	}

	// Opens the room's voice channel without Discord.
	private final class Opener implements ConversationOpener {
		@Override
		public ConversationType type() {
			return ConversationType.VOICE;
		}

		@Override
		public CompletableFuture<ConversationVenue> open(String purpose, Map<Long, ConversationPart> people, ConversationSetup setup) {
			return CompletableFuture.completedFuture(new ConversationVenue(channel, ConversationType.VOICE,
					user -> CompletableFuture.completedFuture(null), user -> CompletableFuture.completedFuture(null),
					() -> CompletableFuture.completedFuture(null)));
		}

		@Override
		public CompletableFuture<ConversationVenue> adopt(Stored stored, ConversationSetup setup) {
			return CompletableFuture.failedFuture(new IllegalStateException("gone"));
		}
	}
}
