package me.whereareiam.yui.common.conversation.venue;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.authority.access.DefaultChannelAccess;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.SelfMember;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;
import net.dv8tion.jda.api.requests.restaction.ChannelAction;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Where a channel or voice conversation is made, how it starts shut, and how its venue closes.
 */
class VenueChannelsTest {
	private static final MappedAtlas ATLAS = MappedAtlas.empty()
			.with("rooms", DiscordKind.CATEGORY, 1L)
			.with("overflow", DiscordKind.CATEGORY, 2L, 3L);

	private final Guild server = mock(Guild.class);
	private final VenueChannels channels = new VenueChannels(new FixedHomeGuild(server), ATLAS);

	@Test
	void category_TheFirstConfiguredOneWithRoom() {
		category(1L, 50);
		Category roomy = category(2L, 3);
		category(3L, 0);

		assertEquals(Optional.of(roomy), channels.category(List.of(CategoryRef.of("rooms"), CategoryRef.of("overflow"))));
		assertEquals(Optional.empty(), channels.category(List.of(CategoryRef.of("rooms"))));
	}

	@Test
	@SuppressWarnings("unchecked")
	void shut_DeniesEveryoneWhatItSaysAndLeavesItToYui() {
		Guild guild = mock(Guild.class);
		Role everyone = mock(Role.class);
		SelfMember self = mock(SelfMember.class);
		when(everyone.getIdLong()).thenReturn(100L);
		when(self.getIdLong()).thenReturn(200L);
		when(guild.getPublicRole()).thenReturn(everyone);
		when(guild.getSelfMember()).thenReturn(self);
		ChannelAction<GuildChannel> action = mock(ChannelAction.class);
		when(action.addRolePermissionOverride(anyLong(), any(), any())).thenReturn(action);
		when(action.addMemberPermissionOverride(anyLong(), any(), any())).thenReturn(action);

		EnumSet<Permission> kept = EnumSet.copyOf(DefaultChannelAccess.SELF);
		kept.add(Permission.VOICE_CONNECT);

		VenueChannels.shut(action, guild, Set.of(Permission.VIEW_CHANNEL, Permission.VOICE_CONNECT));

		verify(action).addRolePermissionOverride(100L, null, Set.of(Permission.VIEW_CHANNEL, Permission.VOICE_CONNECT));
		verify(action).addMemberPermissionOverride(200L, kept, null);
		verifyNoMoreInteractions(action);
	}

	@Test
	@SuppressWarnings("unchecked")
	void kept_LetsPeopleInThroughAuthorityAndDeletesOnClosing() {
		TextChannel channel = mock(TextChannel.class);
		AuditableRestAction<Void> delete = mock(AuditableRestAction.class);
		when(channel.delete()).thenReturn(delete);
		when(delete.reason(anyString())).thenReturn(delete);
		when(delete.submit()).thenReturn(CompletableFuture.completedFuture(null));
		ConversationVenue venue = VenueChannels.kept(channel, ConversationType.CHANNEL);

		venue.getAdmit().apply(7L).join();
		venue.getDismiss().apply(7L).join();
		verifyNoMoreInteractions(channel);
		venue.getClosing().get().join();
		verify(channel).delete();
	}

	private Category category(long id, int channels) {
		Category category = mock(Category.class);
		when(category.getChannels()).thenReturn(Collections.nCopies(channels, mock(GuildChannel.class)));
		when(server.getChannelById(Category.class, id)).thenReturn(category);

		return category;
	}
}
