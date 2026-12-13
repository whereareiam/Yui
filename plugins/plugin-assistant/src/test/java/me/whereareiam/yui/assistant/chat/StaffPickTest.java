package me.whereareiam.yui.assistant.chat;

import net.dv8tion.jda.api.OnlineStatus;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StaffPickTest {
	private static final long ADMINS = 10L;
	private static final long OFFENDER = 99L;

	private final StaffPick pick = new StaffPick();
	private final Guild guild = mock(Guild.class);

	@Test
	void anOnlineMemberOfTheRoles_IsPicked() {
		members(member(1L, OnlineStatus.OFFLINE, false), member(2L, OnlineStatus.ONLINE, false));

		assertEquals(Optional.of(2L), picked());
	}

	@Test
	void theCalls_RotateAmongThoseOnline() {
		members(member(1L, OnlineStatus.ONLINE, false), member(2L, OnlineStatus.ONLINE, false), member(3L, OnlineStatus.ONLINE, false));

		assertEquals(List.of(1L, 2L, 3L, 1L), List.of(picked().orElseThrow(), picked().orElseThrow(), picked().orElseThrow(),
				picked().orElseThrow()));
	}

	@Test
	void nobodyOnline_PicksNobody() {
		members(member(1L, OnlineStatus.IDLE, false), member(2L, OnlineStatus.OFFLINE, false));

		assertEquals(Optional.empty(), picked());
	}

	@Test
	void theOffenderAndBots_AreNeverPicked() {
		members(member(OFFENDER, OnlineStatus.ONLINE, false), member(5L, OnlineStatus.ONLINE, true));

		assertEquals(Optional.empty(), picked());
	}

	private Optional<Long> picked() {
		return pick.pick("chatty", guild, List.of(ADMINS), OFFENDER).map(Member::getIdLong);
	}

	private void members(Member... members) {
		Role admins = mock(Role.class);
		when(guild.getRoleById(ADMINS)).thenReturn(admins);
		when(guild.getMembersWithRoles(admins)).thenReturn(List.of(members));
	}

	private static Member member(long id, OnlineStatus status, boolean bot) {
		User user = mock(User.class);
		when(user.isBot()).thenReturn(bot);
		Member member = mock(Member.class);
		when(member.getIdLong()).thenReturn(id);
		when(member.getUser()).thenReturn(user);
		when(member.getOnlineStatus()).thenReturn(status);

		return member;
	}
}
