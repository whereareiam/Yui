package me.whereareiam.yui.assistant.tool;

import me.whereareiam.parley.feature.profile.model.Profile;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.yui.api.service.FluctlightService;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Mentions;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Resolves the speaker, mentioned members, and unique guild members by name or id, returning empty on ambiguity.
 */
class DiscordProfilesTest {
	private final Exchange exchange = mock(Exchange.class);

	@Test
	void speakerResolvesAuthor() {
		Member author = member(1L, "purpurcof", "Purpur", List.of("Player"));
		Message message = message(author, List.of(), List.of(author), true);

		Optional<Profile> profile = profiles(message).profile(exchange, "speaker");

		assertTrue(profile.isPresent());
		assertEquals("Purpur", profile.get().getName());
	}

	@Test
	void uniqueGuildMemberResolvesWithoutMention() {
		Member author = member(1L, "purpurcof", "Purpur", List.of());
		Member owner = member(2L, "whereareiam", "whereareiam", List.of("Owner"));
		Message message = message(author, List.of(), List.of(author, owner), true);

		Optional<Profile> byName = profiles(message).profile(exchange, "WHEREAREIAM");
		Optional<Profile> byAtName = profiles(message).profile(exchange, "@whereareiam");
		Optional<Profile> byId = profiles(message).profile(exchange, "2");

		assertEquals("whereareiam", byName.orElseThrow().getName());
		assertEquals("Owner", byName.orElseThrow().getFacts().get("roles"));
		assertEquals("whereareiam", byAtName.orElseThrow().getName());
		assertEquals("whereareiam", byId.orElseThrow().getName());
	}

	@Test
	void ambiguousGuildNameReturnsEmpty() {
		Member author = member(1L, "purpurcof", "Purpur", List.of());
		Member first = member(2L, "alex_one", "Alex", List.of());
		Member second = member(3L, "alex_two", "alex", List.of());
		Message message = message(author, List.of(), List.of(author, first, second), true);

		assertTrue(profiles(message).profile(exchange, "Alex").isEmpty());
	}

	@Test
	void mentionWinsEvenWhenAnotherMemberSharesTheNickname() {
		Member author = member(1L, "purpurcof", "Purpur", List.of());
		Member first = member(2L, "alex_one", "Alex", List.of("Staff"));
		Member second = member(3L, "alex_two", "Alex", List.of("Player"));
		Message message = message(author, List.of(second), List.of(author, first, second), true);

		Profile profile = profiles(message).profile(exchange, "Alex").orElseThrow();

		assertEquals("Player", profile.getFacts().get("roles"));
	}

	@Test
	void unknownAndBlankAndDirectMessagesReturnEmpty() {
		Member author = member(1L, "purpurcof", "Purpur", List.of());
		Member owner = member(2L, "whereareiam", "whereareiam", List.of("Owner"));
		Message guildMessage = message(author, List.of(), List.of(author, owner), true);
		Message dmMessage = message(author, List.of(), List.of(author, owner), false);

		assertTrue(profiles(guildMessage).profile(exchange, "where").isEmpty());
		assertTrue(profiles(guildMessage).profile(exchange, "@").isEmpty());
		assertTrue(profiles(dmMessage).profile(exchange, "whereareiam").isEmpty());
	}

	private DiscordProfiles profiles(Message message) {
		FluctlightService fluctlights = mock(FluctlightService.class);
		when(fluctlights.get(anyLong())).thenReturn(Optional.empty());

		return new DiscordProfiles(message, fluctlights);
	}

	private static Message message(Member author, List<Member> mentions, List<Member> guildMembers, boolean fromGuild) {
		Message message = mock(Message.class);
		Mentions mentionSet = mock(Mentions.class);
		Guild guild = mock(Guild.class);
		when(mentionSet.getMembers()).thenReturn(mentions);
		when(guild.getMembers()).thenReturn(guildMembers);
		when(message.getMember()).thenReturn(author);
		when(message.getMentions()).thenReturn(mentionSet);
		when(message.isFromGuild()).thenReturn(fromGuild);
		when(message.getGuild()).thenReturn(guild);

		return message;
	}

	private static Member member(long id, String username, String effectiveName, List<String> roleNames) {
		User user = mock(User.class);
		when(user.getName()).thenReturn(username);
		when(user.getTimeCreated()).thenReturn(OffsetDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC));
		List<Role> roles = roleNames.stream().map(name -> {
			Role role = mock(Role.class);
			when(role.getName()).thenReturn(name);
			return role;
		}).toList();
		Member member = mock(Member.class);
		when(member.getIdLong()).thenReturn(id);
		when(member.getId()).thenReturn(String.valueOf(id));
		when(member.getUser()).thenReturn(user);
		when(member.getEffectiveName()).thenReturn(effectiveName);
		when(member.getTimeJoined()).thenReturn(OffsetDateTime.of(2025, 6, 1, 0, 0, 0, 0, ZoneOffset.UTC));
		when(member.getRoles()).thenReturn(roles);

		return member;
	}
}
