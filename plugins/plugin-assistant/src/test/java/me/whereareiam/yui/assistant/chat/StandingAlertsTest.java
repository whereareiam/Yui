package me.whereareiam.yui.assistant.chat;

import me.whereareiam.parley.feature.standing.model.Stance;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.assistant.model.config.agent.standing.AlertEntry;
import net.dv8tion.jda.api.OnlineStatus;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Yui calls for help in the channel, mentioning only the member she picked, or the roles when nobody is online, and
 * the audit trail records it.
 */
class StandingAlertsTest {
	private static final long ADMINS = 10L;
	private static final long OFFENDER = 99L;
	private static final Stance ANGRY = new Stance(-80, "angry");

	private final RecordingAuditService audit = new RecordingAuditService();
	private final StandingAlerts alerts = new StandingAlerts(new StaffPick(), MappedAtlas.empty().with("admins", DiscordKind.ROLE, ADMINS),
			new KeyTextService(), new PlainEmbeds(), audit);
	private final Guild guild = mock(Guild.class);
	private final Role admins = mock(Role.class);
	private final MessageChannelUnion channel = mock(MessageChannelUnion.class);
	private final MessageCreateAction sent = mock(MessageCreateAction.class);
	private final AlertEntry alert = new AlertEntry();

	@BeforeEach
	void setUp() {
		when(guild.getRoleById(ADMINS)).thenReturn(admins);
		when(channel.getAsMention()).thenReturn("<#100>");
		when(channel.sendMessage(anyString())).thenReturn(sent);
		when(sent.setAllowedMentions(anyCollection())).thenReturn(sent);
		when(sent.mentionUsers(anyLong())).thenReturn(sent);
		when(sent.mentionRoles(anyCollection())).thenReturn(sent);
		alert.setBand("angry");
		alert.setRoles(List.of(RoleRef.of("admins")));
	}

	@Test
	void anOnlineHelper_IsCalledByName_AndOnlyTheyArePinged() {
		Member helper = helper();
		when(guild.getMembersWithRoles(admins)).thenReturn(List.of(helper));

		alerts.fell("chatty", alert, message(), ANGRY);

		verify(channel).sendMessage("assistant.assistant.bullied <@7> <@99>");
		verify(sent).setAllowedMentions(List.of());
		verify(sent).mentionUsers(7L);
		verify(sent, never()).mentionRoles(anyCollection());
	}

	@Test
	void nobodyOnline_CallsTheRoles() {
		when(guild.getMembersWithRoles(admins)).thenReturn(List.of());

		alerts.fell("chatty", alert, message(), ANGRY);

		verify(channel).sendMessage("assistant.assistant.bullied-nobody-online <@&10> <@99>");
		verify(sent).mentionRoles(List.of("10"));
	}

	@Test
	void theAuditTrail_RecordsTheMemberTheChannelTheMessageAndThePoints() {
		when(guild.getMembersWithRoles(admins)).thenReturn(List.of());

		alerts.fell("chatty", alert, message(), ANGRY);

		assertEquals(List.of("assistant.standing assistant.audit.standing.description <@99> -80 <#100> https://discord.com/m/1"),
				audit.recorded());
	}

	private Message message() {
		User author = mock(User.class);
		when(author.getIdLong()).thenReturn(OFFENDER);
		Message message = mock(Message.class);
		when(message.getAuthor()).thenReturn(author);
		when(message.getGuild()).thenReturn(guild);
		when(message.getChannel()).thenReturn(channel);
		when(message.getJumpUrl()).thenReturn("https://discord.com/m/1");

		return message;
	}

	private static Member helper() {
		User user = mock(User.class);
		Member member = mock(Member.class);
		when(member.getIdLong()).thenReturn(7L);
		when(member.getUser()).thenReturn(user);
		when(member.getOnlineStatus()).thenReturn(OnlineStatus.ONLINE);
		when(member.getAsMention()).thenReturn("<@7>");

		return member;
	}
}
