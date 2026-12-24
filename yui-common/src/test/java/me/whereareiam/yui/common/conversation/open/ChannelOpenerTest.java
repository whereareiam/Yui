package me.whereareiam.yui.common.conversation.open;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.conversation.config.ChannelOptions;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.authority.access.DefaultChannelAccess;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.config.ConversationsTemplate;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import me.whereareiam.yui.common.conversation.venue.VenueChannels;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.SelfMember;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.requests.restaction.ChannelAction;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * A channel conversation's channel: made in the named category with its name, shut to everyone but Yui and given no
 * overwrite of its people or staff, since Authority lets them in; its greeting goes to it.
 */
class ChannelOpenerTest {
	private static final long MARA = 7L;

	private final Guild guild = mock(Guild.class);
	private final Conversations settings = new ConversationsTemplate().supply(new Conversations());
	private final TextChannel channel = mock(TextChannel.class);
	private ChannelAction<TextChannel> action;
	private ChannelOpener opener;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		MappedAtlas atlas = MappedAtlas.empty().with("tickets", DiscordKind.CATEGORY, 1L);
		opener = new ChannelOpener(new FixedHomeGuild(guild), new VenueChannels(new FixedHomeGuild(guild), atlas));

		Role everyone = mock(Role.class);
		SelfMember self = mock(SelfMember.class);
		when(everyone.getIdLong()).thenReturn(100L);
		when(self.getIdLong()).thenReturn(200L);
		when(guild.getPublicRole()).thenReturn(everyone);
		when(guild.getSelfMember()).thenReturn(self);

		action = mock(ChannelAction.class);
		when(action.addRolePermissionOverride(anyLong(), any(), any())).thenReturn(action);
		when(action.addMemberPermissionOverride(anyLong(), any(), any())).thenReturn(action);
		when(action.submit()).thenReturn(CompletableFuture.completedFuture(channel));

		Category category = mock(Category.class);
		when(category.getGuild()).thenReturn(guild);
		when(category.createTextChannel(anyString())).thenReturn(action);
		when(guild.getChannelById(Category.class, 1L)).thenReturn(category);

		MessageCreateAction greeting = mock(MessageCreateAction.class);
		when(greeting.submit()).thenReturn(CompletableFuture.completedFuture(null));
		when(channel.sendMessage(anyString())).thenReturn(greeting);
	}

	@Test
	void open_MakesAShutTextChannelWithItsNameAndLimitAndNoMembersOverwrite() {
		ConversationOptions options = ConversationOptions.builder()
				.channel(ChannelOptions.builder().category(CategoryRef.of("tickets")).build())
				.texts(new ConversationOptions.Texts("ticket-mara", "Welcome", null))
				.staff(List.of(RoleRef.of("300")))
				.build();

		ConversationVenue venue = opener.open("tickets", Map.of(MARA, ConversationPart.MEMBER), setup(options)).join();

		assertSame(channel, venue.getChannel());
		assertEquals(ConversationType.CHANNEL, venue.getType());
		verify(action).addRolePermissionOverride(100L, null, EnumSet.of(Permission.VIEW_CHANNEL));
		verify(action).addMemberPermissionOverride(200L, DefaultChannelAccess.self(Set.of()), null);
		verify(action).submit();
		verifyNoMoreInteractions(action);
		verify(channel).sendMessage("<@7> Welcome");
	}

	@Test
	void open_WithoutACategory_FailsTheType() {
		settings.getDefaults().getChannel().setCategories(List.of());

		ConversationSetup setup = setup(ConversationOptions.none());

		assertTrue(opener.open("tickets", Map.of(MARA, ConversationPart.MEMBER), setup).isCompletedExceptionally());
	}

	private ConversationSetup setup(ConversationOptions options) {
		return ConversationSetup.of(settings, options, 1);
	}
}
