package me.whereareiam.yui.common.role;

import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.RecordingAuditService;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;
import net.dv8tion.jda.api.requests.restaction.CacheRestAction;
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
 * Roles of a fact as its source answers them: only those the member does not hold as asked change, with the reason
 * {@code <fact> <value>}, and the change is one audit entry.
 */
class FactRoleWriterTest {
	private static final long MEMBER = 42L;

	private final RecordingAuditService audit = new RecordingAuditService();
	private Guild guild;
	private Member member;
	private Role german;
	private Role english;
	private Role verified;
	private AuditableRestAction<Void> given;
	private AuditableRestAction<Void> taken;
	private FactRoleWriter writer;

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
		CacheRestAction<Member> retrieval = mock(CacheRestAction.class);
		when(retrieval.submit()).thenReturn(CompletableFuture.completedFuture(member));
		when(guild.retrieveMemberById(MEMBER)).thenReturn(retrieval);

		given = action();
		taken = action();
		when(guild.addRoleToMember(any(Member.class), any(Role.class))).thenReturn(given);
		when(guild.removeRoleFromMember(any(Member.class), any(Role.class))).thenReturn(taken);

		RoleChangeEntry entry = new RoleChangeEntry(new KeyTextService(), audit, new PlainEmbeds());
		writer = new FactRoleWriter(new FixedHomeGuild(guild), MappedAtlas.empty(), entry);
	}

	@Test
	void hold_ChangesOnlyTheRolesNotHeldAsAsked() {
		writer.hold(MEMBER, "language", List.of(
				new FactRole(RoleRef.of("100"), true, "de"),
				new FactRole(RoleRef.of("200"), false, "en-US"),
				new FactRole(RoleRef.of("300"), true, null)
		)).join();

		verify(guild).addRoleToMember(member, german);
		verify(given).reason("language de");
		verify(guild).removeRoleFromMember(member, english);
		verify(taken).reason("language en-US");
		verify(guild, never()).addRoleToMember(member, verified);
		assertEquals(1, audit.recorded().size());
		assertTrue(audit.recorded().getFirst().startsWith(Constants.AuditEntries.MEMBER_ROLE), audit.recorded().getFirst());
	}

	@Test
	void hold_WithNothingToChange_PostsNothing() {
		writer.hold(MEMBER, "onboarding:verified", List.of(new FactRole(RoleRef.of("300"), true, null))).join();

		verify(given, never()).reason(any());
		assertEquals(List.of(), audit.recorded());
	}

	@Test
	void aRoleTheGuildDoesNotHave_IsSkipped() {
		writer.hold(MEMBER, "interests:topics", List.of(new FactRole(RoleRef.of("999"), true, "gaming"))).join();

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
