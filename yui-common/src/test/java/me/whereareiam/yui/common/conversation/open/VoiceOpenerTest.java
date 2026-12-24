package me.whereareiam.yui.common.conversation.open;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.conversation.config.VoiceOptions;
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
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.requests.restaction.ChannelAction;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * A voice conversation's channel: made in the named category with its name and member limit, shut to everyone but Yui
 * and given no member's overwrite, since Authority lets its people in; its greeting goes to its chat.
 */
class VoiceOpenerTest {
	private static final long MARA = 7L;

	private final Guild guild = mock(Guild.class);
	private final Conversations settings = new ConversationsTemplate().supply(new Conversations());
	private final VoiceChannel channel = mock(VoiceChannel.class);
	private ChannelAction<VoiceChannel> action;
	private VoiceOpener opener;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		MappedAtlas atlas = MappedAtlas.empty().with("rooms", DiscordKind.CATEGORY, 1L);
		opener = new VoiceOpener(new FixedHomeGuild(guild), new VenueChannels(new FixedHomeGuild(guild), atlas));

		Role everyone = mock(Role.class);
		SelfMember self = mock(SelfMember.class);
		when(everyone.getIdLong()).thenReturn(100L);
		when(self.getIdLong()).thenReturn(200L);
		when(guild.getPublicRole()).thenReturn(everyone);
		when(guild.getSelfMember()).thenReturn(self);

		action = mock(ChannelAction.class);
		when(action.setUserlimit(anyInt())).thenReturn(action);
		when(action.addRolePermissionOverride(anyLong(), any(), any())).thenReturn(action);
		when(action.addMemberPermissionOverride(anyLong(), any(), any())).thenReturn(action);
		when(action.submit()).thenReturn(CompletableFuture.completedFuture(channel));

		Category category = mock(Category.class);
		when(category.getGuild()).thenReturn(guild);
		when(category.createVoiceChannel(anyString())).thenReturn(action);
		when(guild.getChannelById(Category.class, 1L)).thenReturn(category);

		MessageCreateAction greeting = mock(MessageCreateAction.class);
		when(greeting.submit()).thenReturn(CompletableFuture.completedFuture(null));
		when(channel.sendMessage(anyString())).thenReturn(greeting);
	}

	@Test
	void open_MakesAShutVoiceChannelWithItsNameAndLimitAndNoMembersOverwrite() {
		ConversationOptions options = ConversationOptions.builder()
				.voice(VoiceOptions.builder().category(CategoryRef.of("rooms")).limit(5).build())
				.texts(new ConversationOptions.Texts("Mara's room", "Welcome", null))
				.build();

		EnumSet<Permission> self = EnumSet.copyOf(DefaultChannelAccess.SELF);
		self.add(Permission.VOICE_CONNECT);

		ConversationVenue venue = opener.open("rooms", Map.of(MARA, ConversationPart.MEMBER), setup(options)).join();

		assertSame(channel, venue.getChannel());
		assertEquals(ConversationType.VOICE, venue.getType());
		verify(action).setUserlimit(5);
		verify(action).addRolePermissionOverride(100L, null, EnumSet.of(Permission.VIEW_CHANNEL, Permission.VOICE_CONNECT));
		verify(action).addMemberPermissionOverride(200L, self, null);
		verify(action).submit();
		verifyNoMoreInteractions(action);
		verify(channel).sendMessage("<@7> Welcome");
	}

	@Test
	void open_WithoutACategory_FailsTheType() {
		settings.getDefaults().getVoice().setCategories(List.of());

		ConversationSetup setup = setup(ConversationOptions.none());

		assertTrue(opener.open("rooms", Map.of(MARA, ConversationPart.MEMBER), setup).isCompletedExceptionally());
	}

	private ConversationSetup setup(ConversationOptions options) {
		return ConversationSetup.of(settings, options, 1);
	}
}
