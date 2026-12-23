package me.whereareiam.yui.common.role;

import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.service.RecordingAuditService;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Roles as a member should hold them: only those they do not hold as asked change, with their reason, and the change is
 * one audit entry.
 */
class RoleWriterTest {
	private static final long MEMBER = 42L;

	private final RecordingAuditService audit = new RecordingAuditService();
	private Guild guild;
	private Member member;
	private Role german;
	private Role english;
	private Role verified;
	private AuditableRestAction<Void> given;
	private AuditableRestAction<Void> taken;
	private RoleWriter writer;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		guild = mock(Guild.class);
		german = role(guild, 100L);
		english = role(guild, 200L);
		verified = role(guild, 300L);

		member = mock(Member.class);
		when(member.getIdLong()).thenReturn(MEMBER);
		when(member.getGuild()).thenReturn(guild);
		when(member.getRoles()).thenReturn(List.of(english, verified));

		given = action();
		taken = action();
		when(guild.addRoleToMember(any(Member.class), any(Role.class))).thenReturn(given);
		when(guild.removeRoleFromMember(any(Member.class), any(Role.class))).thenReturn(taken);

		RoleChangeEntry entry = new RoleChangeEntry(new KeyTextService(), audit, new PlainEmbeds());
		writer = new RoleWriter(MappedAtlas.empty(), entry);
	}

	@Test
	void hold_ChangesOnlyTheRolesNotHeldAsAsked() {
		writer.hold(member, List.of(
				new HeldRole(RoleRef.of("100"), true, "language"),
				new HeldRole(RoleRef.of("200"), false, "interests:picked"),
				new HeldRole(RoleRef.of("300"), true, "onboarding:verified")
		)).join();

		verify(guild).addRoleToMember(member, german);
		verify(given).reason("language");
		verify(guild).removeRoleFromMember(member, english);
		verify(taken).reason("interests:picked");
		verify(guild, never()).addRoleToMember(member, verified);
		assertEquals(1, audit.recorded().size());
		assertTrue(audit.recorded().getFirst().startsWith(Constants.AuditEntries.MEMBER_ROLE), audit.recorded().getFirst());
	}

	@Test
	void hold_WithNothingToChange_PostsNothing() {
		writer.hold(member, List.of(new HeldRole(RoleRef.of("300"), true, "onboarding:verified"))).join();

		verify(given, never()).reason(any());
		assertEquals(List.of(), audit.recorded());
	}

	@Test
	void aRoleTheGuildDoesNotHave_IsSkipped() {
		writer.hold(member, List.of(new HeldRole(RoleRef.of("999"), true, "language"))).join();

		verify(given, never()).reason(any());
		assertEquals(List.of(), audit.recorded());
	}

	private static Role role(Guild guild, long id) {
		Role role = mock(Role.class);
		when(role.getName()).thenReturn("role " + id);
		when(role.getAsMention()).thenReturn("<@&" + id + ">");
		when(guild.getRoleById(id)).thenReturn(role);

		return role;
	}

	@SuppressWarnings("unchecked")
	private static AuditableRestAction<Void> action() {
		AuditableRestAction<Void> action = mock(AuditableRestAction.class);
		when(action.reason(any())).thenReturn(action);
		when(action.submit()).thenReturn(CompletableFuture.completedFuture(null));

		return action;
	}
}
