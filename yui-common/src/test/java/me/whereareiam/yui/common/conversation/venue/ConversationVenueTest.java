package me.whereareiam.yui.common.conversation.venue;

import me.whereareiam.yui.api.type.ConversationType;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.PrivateChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.managers.channel.concrete.ThreadChannelManager;
import net.dv8tion.jda.api.managers.channel.concrete.VoiceChannelManager;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Who is present in a venue, and its name and member limit sent to Discord only when they differ.
 */
class ConversationVenueTest {
	@Test
	void present_IsWhoIsInTheVoiceChannelWithoutBots() {
		VoiceChannel channel = mock(VoiceChannel.class);
		List<Member> members = List.of(member(7L, false), member(8L, true));
		when(channel.getMembers()).thenReturn(members);

		assertEquals(Set.of(7L), venue(channel, ConversationType.VOICE).present());
		assertEquals(Set.of(), venue(mock(ThreadChannel.class), ConversationType.THREAD).present());
	}

	@Test
	void rename_SendsOnlyANameThatDiffers() {
		ThreadChannel thread = mock(ThreadChannel.class);
		ThreadChannelManager manager = mock(ThreadChannelManager.class);
		when(thread.getName()).thenReturn("help");
		when(thread.getManager()).thenReturn(manager);
		when(manager.setName(anyString())).thenReturn(manager);
		when(manager.submit()).thenReturn(CompletableFuture.completedFuture(null));
		ConversationVenue venue = venue(thread, ConversationType.THREAD);

		venue.rename("help").join();
		verify(thread, never()).getManager();
		venue.rename("solved").join();
		verify(manager).setName("solved");
	}

	@Test
	void rename_ADirectMessage_IsRefused() {
		ConversationVenue venue = venue(mock(PrivateChannel.class), ConversationType.DIRECT);

		CompletionException refused = assertThrows(CompletionException.class, () -> venue.rename("x").join());

		assertInstanceOf(UnsupportedOperationException.class, refused.getCause());
	}

	@Test
	void limitUsers_SendsOnlyALimitThatDiffersWithinDiscordsRange() {
		VoiceChannel channel = mock(VoiceChannel.class);
		VoiceChannelManager manager = mock(VoiceChannelManager.class);
		when(channel.getUserLimit()).thenReturn(5);
		when(channel.getManager()).thenReturn(manager);
		when(manager.setUserLimit(anyInt())).thenReturn(manager);
		when(manager.submit()).thenReturn(CompletableFuture.completedFuture(null));
		ConversationVenue venue = venue(channel, ConversationType.VOICE);

		venue.limitUsers(5).join();
		verify(channel, never()).getManager();
		venue.limitUsers(0).join();
		verify(manager).setUserLimit(0);
		CompletionException tooMany = assertThrows(CompletionException.class, () -> venue.limitUsers(100).join());
		assertInstanceOf(IllegalArgumentException.class, tooMany.getCause());
		ConversationVenue thread = venue(mock(ThreadChannel.class), ConversationType.THREAD);
		CompletionException noLimit = assertThrows(CompletionException.class, () -> thread.limitUsers(2).join());
		assertInstanceOf(UnsupportedOperationException.class, noLimit.getCause());
	}

	private static ConversationVenue venue(MessageChannel channel, ConversationType type) {
		return new ConversationVenue(channel, type, user -> CompletableFuture.completedFuture(null),
				user -> CompletableFuture.completedFuture(null), () -> CompletableFuture.completedFuture(null));
	}

	private static Member member(long id, boolean bot) {
		User user = mock(User.class);
		when(user.isBot()).thenReturn(bot);
		Member member = mock(Member.class);
		when(member.getUser()).thenReturn(user);
		when(member.getIdLong()).thenReturn(id);

		return member;
	}
}
