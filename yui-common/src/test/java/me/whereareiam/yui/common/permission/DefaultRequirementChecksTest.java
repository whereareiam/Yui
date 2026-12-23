package me.whereareiam.yui.common.permission;

import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.model.Part;
import me.whereareiam.conditia.model.Situation;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.requests.restaction.CacheRestAction;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The actor of every check is built one way: the user, their membership of Yui's guild wherever they act, and their
 * fluctlight; an interaction is a part of the situation too, and a caller adds parts of its own beside the actor.
 */
class DefaultRequirementChecksTest {
	private static final long USER = 42L;
	private static final Part<String> HEARD = Part.of("heard", String.class);

	private final Place place = new Place();
	private Guild guild;
	private User user;
	private Member member;
	private DefaultRequirementChecks checks;

	@BeforeEach
	void setUp() {
		guild = mock(Guild.class);
		user = mock(User.class);
		when(user.getIdLong()).thenReturn(USER);
		member = mock(Member.class);
		when(member.getUser()).thenReturn(user);
		when(member.getGuild()).thenReturn(guild);
		when(guild.getMember(user)).thenReturn(member);

		checks = new DefaultRequirementChecks(new FixedHomeGuild(guild), new InMemoryFluctlightService(DiscordLocale.GERMAN));
	}

	@Test
	void aMember_IsTheActorAlone() {
		assertTrue(checks.check(place, member).join().passed());

		Situation situation = place.checked.getFirst();
		Actor actor = situation.get(PermissionParts.ACTOR);
		assertSame(user, actor.getUser());
		assertEquals(Optional.of(member), actor.member());
		assertEquals(DiscordLocale.GERMAN, actor.getFluctlight().getPrimaryLanguage());
		assertFalse(situation.has(PermissionParts.LOCATION));
	}

	@Test
	void aMemberKnownByTheirId_IsTheActorAlone() {
		when(guild.getMemberById(USER)).thenReturn(member);

		checks.check(place, USER).join();

		Actor actor = place.checked.getFirst().get(PermissionParts.ACTOR);
		assertSame(user, actor.getUser());
		assertEquals(Optional.of(member), actor.member());
	}

	@Test
	@SuppressWarnings("unchecked")
	void anIdDiscordsCacheDoesNotHold_IsAskedOfDiscord() {
		JDA jda = mock(JDA.class);
		CacheRestAction<User> retrieved = mock(CacheRestAction.class);
		when(retrieved.submit()).thenReturn(CompletableFuture.completedFuture(user));
		when(jda.retrieveUserById(USER)).thenReturn(retrieved);
		when(guild.getJDA()).thenReturn(jda);

		checks.check(place, USER).join();

		Actor actor = place.checked.getFirst().get(PermissionParts.ACTOR);
		assertSame(user, actor.getUser());
		assertEquals(Optional.of(member), actor.member());
	}

	@Test
	void anInteractionInADirectMessage_HasTheMembershipOfYuisGuild_AndIsOutsideAServer() {
		IReplyCallback interaction = mock(IReplyCallback.class);
		when(interaction.getUser()).thenReturn(user);

		checks.check(place, interaction).join();

		Situation situation = place.checked.getFirst();
		assertEquals(Optional.of(member), situation.get(PermissionParts.ACTOR).member());
		assertFalse(situation.get(PermissionParts.LOCATION).inServer());
	}

	@Test
	void aMessageInAnotherServer_HasTheMembershipOfYuisGuild() {
		Guild other = mock(Guild.class);
		Member elsewhere = mock(Member.class);
		when(elsewhere.getGuild()).thenReturn(other);
		Message message = mock(Message.class);
		when(message.getAuthor()).thenReturn(user);
		when(message.isFromGuild()).thenReturn(true);
		when(message.getMember()).thenReturn(elsewhere);

		checks.check(place, message).join();

		assertEquals(Optional.of(member), place.checked.getFirst().get(PermissionParts.ACTOR).member());
	}

	@Test
	void aMessageWithPartsOfTheCallers_HasThemBesideTheActorAndWhereItWasWritten() {
		Message message = mock(Message.class);
		MessageChannelUnion channel = mock(MessageChannelUnion.class);
		when(message.getAuthor()).thenReturn(user);
		when(message.isFromGuild()).thenReturn(true);
		when(message.getChannel()).thenReturn(channel);

		checks.check(place, message, situation -> situation.and(HEARD, "hello")).join();

		Situation situation = place.checked.getFirst();
		assertSame(user, situation.get(PermissionParts.ACTOR).getUser());
		assertTrue(situation.get(PermissionParts.LOCATION).inServer());
		assertEquals(Optional.of(channel), situation.get(PermissionParts.LOCATION).channel());
		assertEquals("hello", situation.get(HEARD));
	}

	@Test
	void aCallersPart_NeverReplacesTheActor() {
		Message message = mock(Message.class);
		when(message.getAuthor()).thenReturn(user);
		Actor stranger = new Actor(mock(User.class), null, new InMemoryFluctlightService(DiscordLocale.FRENCH).get(user));

		CompletableFuture<Verdict> check = checks.check(place, message, situation -> situation.and(PermissionParts.ACTOR, stranger));

		CompletionException failure = assertThrows(CompletionException.class, check::join);
		assertTrue(failure.getCause() instanceof IllegalArgumentException);
		assertTrue(place.checked.isEmpty());
	}

	/** A place every situation passes, which notes the situations. */
	private static final class Place implements DeferredPlace {
		private final List<Situation> checked = new ArrayList<>();

		@Override
		public @NotNull String path() {
			return "test.requires";
		}

		@Override
		public @NotNull CompletionStage<Verdict> check(@NotNull Situation situation) {
			checked.add(situation);
			return CompletableFuture.completedFuture(new Verdict.Passed());
		}

		@Override
		public @NotNull SequencedMap<String, String> conditions() {
			return new LinkedHashMap<>();
		}

		@Override
		public @NotNull SequencedMap<String, String> wording() {
			return new LinkedHashMap<>();
		}

		@Override
		public void close() {
			checked.clear();
		}
	}
}
