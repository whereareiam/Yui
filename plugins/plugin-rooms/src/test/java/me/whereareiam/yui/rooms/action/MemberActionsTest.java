package me.whereareiam.yui.rooms.action;

import com.fasterxml.jackson.databind.ObjectMapper;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The member pickers of a room's panel: the owner's picks, bots left out, are invited or kicked.
 */
class MemberActionsTest {
	private static final long OWNER = 10;
	private static final long FRIEND = 11;
	private static final long BOT = 12;

	private final RoomsTestbed testbed = new RoomsTestbed();
	private final RecordingReplies replies = new RecordingReplies();
	private final MemberActions actions = new MemberActions(new OwnedRoom(testbed.getRegistry()), testbed.getRooms(), replies);
	private final Room room = testbed.open(OWNER, Setup.first(Departure.PASS_ON, 0));

	@Test
	void theOwnersPicks_AreInvited_BotsLeftOut() {
		actions.invite(owner(), new MemberActions.Picks(List.of(FRIEND, BOT)));

		assertEquals(Set.of(FRIEND), testbed.now(room).invited());
		assertEquals(List.of("success rooms.settings.applied"), replies.recorded());
	}

	@Test
	void thePickersIds_AreReadIntoTheInput() {
		ObjectMapper mapper = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty).mapper();

		MemberActions.Picks picks = mapper.convertValue(Map.of("members", List.of("11", "12")), MemberActions.Picks.class);

		assertEquals(List.of(FRIEND, BOT), picks.getMembers());
		assertEquals(FRIEND, mapper.convertValue(Map.of("member", "11"), ManageActions.Pick.class).getMember());
	}

	private ActionContext owner() {
		Member friend = member(FRIEND, false);
		Member bot = member(BOT, true);
		Guild guild = mock(Guild.class);
		when(guild.getMemberById(FRIEND)).thenReturn(friend);
		when(guild.getMemberById(BOT)).thenReturn(bot);
		IReplyCallback interaction = mock(IReplyCallback.class);
		when(interaction.getGuild()).thenReturn(guild);

		return new ActionContext(RoomsTestbed.member(OWNER), interaction, testbed.getChannel(), null, null);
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
