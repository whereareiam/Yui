package me.whereareiam.yui.identica.account;

import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.identica.FakeInstance;
import me.whereareiam.yui.identica.IdenticaTestbed;
import me.whereareiam.yui.identica.Press;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static me.whereareiam.yui.identica.IdenticaTestbed.ACCOUNT;
import static me.whereareiam.yui.identica.IdenticaTestbed.MEMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests an account as its member sees it, and what each of its buttons does.
 */
class AccountControlsTest {
	private static final String ONLINE = "\"online\":true,\"since\":1797965000000,\"notices\":true,"
			+ "\"confirmationAvailable\":true,\"passwordReset\":true";
	private static final String CONFIRMED = "\"online\":false,\"lastSeen\":1797958800000,"
			+ "\"confirmation\":true,\"confirmationAvailable\":true,\"passwordReset\":true";
	private static final String BLOCKED = "\"online\":false,\"blockedSince\":1797965000000,\"notices\":true,\"passwordReset\":true";

	private final IdenticaTestbed yui = new IdenticaTestbed();
	private String state = ONLINE;
	private String outcome = "{\"status\":\"OK\"}";
	private final FakeInstance proxy = yui.instance("proxy-1").answering(message ->
			message.path("type").asText().equals("account.show") ? accounts(state) : message.path("type").asText().equals("links.list")
					? "{\"status\":\"OK\",\"links\":[]}" : outcome);

	@AfterEach
	void close() {
		yui.close();
	}

	@Test
	void anAccountOnline_IsItsHeadAndASentence_WithWhatMakesSense() {
		Press view = view();

		assertEquals("Mira", view.embed().getTitle());
		assertEquals("**Online** since <t:1797965000:t>.\n"
						+ "Logins are **not confirmed** in Discord. You get a notice for each new login.",
				view.embed().getDescription());
		assertEquals("https://mc-heads.net/avatar/Mira/96", view.embed().getThumbnail().getUrl());
		assertEquals(List.of("Kick", "Confirm logins: turn on", "Login notices: turn off", "Reset password", "Block", "Unlink"),
				view.labels());
	}

	@Test
	void aConfirmedAccountOffline_SaysWhenItWasSeen() {
		state = CONFIRMED;
		Press view = view();

		assertEquals("**Offline**, last seen <t:1797958800:R>.\nEach login **waits for your Yes** in Discord.",
				view.embed().getDescription());
		assertEquals(List.of("Confirm logins: turn off", "Reset password", "Block", "Unlink"), view.labels());
	}

	@Test
	void aBlockedAccount_OffersToUnblock() {
		state = BLOCKED;
		Press view = view();

		assertEquals("**Blocked** since <t:1797965000:t>. Nobody can log in until you unblock it.", view.embed().getDescription());
		assertEquals(List.of("Unblock", "Reset password", "Unlink"), view.labels());
	}

	@Test
	void theView_IsInTheMembersLanguage() {
		User member = mock(User.class);
		when(member.getIdLong()).thenReturn(MEMBER);
		yui.getTexts().getPeople().put(Fluctlight.builder().user(member).primaryLanguage(DiscordLocale.RUSSIAN).build());
		Press view = view();

		assertEquals("**В сети** с <t:1797965000:t>.\nВход **не подтверждается** в Discord. О каждом новом входе приходит уведомление.",
				view.embed().getDescription());
		assertEquals("Отключить от сервера", view.labels().getFirst());
	}

	@Test
	void theHead_ComesFromEachNetworksOwnService_OrIsLeftOut() {
		String own = """
				networks:
				  lantern:
				    key: %1$s
				    head: none
				  harbour:
				    key: %1$s
				    head: "https://skins.example.com/{id}.png?name={name}"
				""".formatted(IdenticaTestbed.KEY);
		try (IdenticaTestbed networks = new IdenticaTestbed(own)) {
			for (String network : List.of("lantern", "harbour"))
				networks.instance(network, IdenticaTestbed.KEY, "proxy-1").answering(message -> accounts(ONLINE)).start();

			assertNull(view(networks, "lantern", null).embed().getThumbnail());
			assertEquals("https://skins.example.com/" + ACCOUNT + ".png?name=Mira",
					view(networks, "harbour", null).embed().getThumbnail().getUrl());
		}
	}

	@Test
	void aMemberWithoutAnAccount_IsToldHowToLinkOne() {
		state = null;
		Press view = view();

		assertEquals("No account linked yet", view.embed().getTitle());
		assertEquals(List.of("Enter the code"), view.labels());
	}

	@Test
	void ofSeveralAccounts_TheMemberPicksOne() {
		try (IdenticaTestbed several = new IdenticaTestbed()) {
			String accounts = "[{\"id\":\"a\",\"name\":\"Mira\"},{\"id\":\"b\",\"name\":\"Moss\"}]";
			several.instance("proxy-1").answering(message -> "{\"status\":\"OK\",\"accounts\":" + accounts + "}").start();

			assertEquals("Which account?", view(several, null).embed().getTitle());
			assertEquals("Moss", view(several, "b").embed().getTitle());
			assertEquals("Which account?", view(several, "gone").embed().getTitle());
		}
	}

	@Test
	void aNetworkWithNobodyOnline_SaysSo() {
		Press press = Press.none();
		yui.bean(AccountViews.class).show(press.interaction(IReplyCallback.class, MEMBER), "lantern", null);

		assertTrue(press.changedNothing());
		assertEquals(List.of("warning identica.network.problem.offline"), yui.getReplies().recorded());
	}

	@Test
	void eachButton_AsksItsAction_AndShowsTheAccountAgain() {
		Press view = view();
		state = BLOCKED;
		Press blocked = press(view, "Block", true);

		assertEquals(List.of("Unblock", "Reset password", "Unlink"), blocked.labels());
		assertTrue(proxy.asked().contains("account.block"));
		assertFalse(proxy.asked().contains("account.kick"));

		press(blocked, "Unblock", true);
		press(view, "Kick", true);
		press(view, "Login notices: turn off", true);
		assertTrue(proxy.asked().containsAll(List.of("account.unblock", "account.kick", "notices.set")));
		assertEquals(ACCOUNT, proxy.last().path("account").asText(ACCOUNT));
	}

	@Test
	void unlinkingAnAccountWithConfirmation_TellsToTurnItOffFirst() {
		state = CONFIRMED;
		Press view = view();
		outcome = "{\"status\":\"CONFIRMATION_ON\"}";

		Press press = press(view, "Unlink", true);

		assertTrue(press.changedNothing());
		assertEquals(List.of("warning identica.account.problem.confirmation-on"), yui.getReplies().recorded());
	}

	@Test
	void turningConfirmationOn_FirstSendsADirectMessage_AndIsFinishedInTheGame() {
		Press view = view();
		outcome = "{\"status\":\"ASK_IN_GAME\"}";
		press(view, "Confirm logins: turn on", true);

		assertEquals(1, yui.getNotes().sent().size());
		assertEquals("confirmation.set", proxy.last().path("type").asText());
		assertTrue(proxy.last().path("on").asBoolean());
		assertEquals(List.of("info identica.account.result.finish-in-game"), yui.getReplies().recorded());
	}

	@Test
	void turningConfirmationOn_IsNotAsked_WhenNoDirectMessageReachesTheMember() {
		Press view = view();
		yui.getNotes().unreachable(MEMBER);
		press(view, "Confirm logins: turn on", true);

		assertTrue(!proxy.asked().contains("confirmation.set"));
		assertEquals(List.of("warning identica.account.problem.unreachable"), yui.getReplies().recorded());
	}

	@Test
	void turningConfirmationOn_NeedsThePlayerInTheGame() {
		Press view = view();
		outcome = "{\"status\":\"NOT_ONLINE\"}";
		press(view, "Confirm logins: turn on", true);

		assertEquals(List.of("warning identica.account.problem.join-first"), yui.getReplies().recorded());
	}

	@Test
	void theResetCode_ComesWithTheCommandThatTakesIt() {
		Press view = view();
		outcome = "{\"status\":\"OK\",\"code\":\"R3SET\",\"expiresAt\":1797966600000}";
		press(view, "Reset password", true);

		String reply = yui.getReplies().recorded().getFirst();
		assertTrue(reply.contains("`/resetpassword <code> <new password>`"), reply);
		assertFalse(reply.contains("recovery code"), reply);
	}

	@Test
	void theResetCode_IsShownInAPrivateReplyAlone() {
		Press view = view();
		outcome = "{\"status\":\"OK\",\"code\":\"R3SET\",\"expiresAt\":1797966600000,\"needsRecoveryCode\":true}";
		Press press = press(view, "Reset password", true);

		assertTrue(press.changedNothing());
		assertEquals(List.of(), yui.getNotes().sent());
		assertEquals(1, yui.getReplies().recorded().size());
		String reply = yui.getReplies().recorded().getFirst();
		assertTrue(reply.contains("`/resetpassword <code> <new password> <recovery code>`"), reply);
		assertTrue(reply.contains("One of your recovery codes is needed too"), reply);
	}

	@Test
	void aButton_StillWorksAfterARestart() {
		Press view = view();
		yui.restart();
		FakeInstance again = yui.instance("proxy-1").answering(message -> accounts(ONLINE)).start();

		press(view, "Kick", true);

		assertTrue(again.asked().contains("account.kick"));
	}

	@Test
	void anInstanceThatStaysSilent_IsSaidToBe() {
		Press view = view();
		outcome = null;
		press(view, "Unlink", true);
		yui.pass(Duration.ofSeconds(10));

		assertEquals(List.of("warning identica.network.problem.no-answer"), yui.getReplies().recorded());
	}

	private Press view() {
		if (!proxy.isHeld()) proxy.start();

		return view(yui, null);
	}

	private Press press(Press view, String label, boolean guild) {
		return Press.button(yui, view.button(label), MEMBER, guild);
	}

	private static Press view(IdenticaTestbed yui, String account) {
		return view(yui, "lantern", account);
	}

	private static Press view(IdenticaTestbed yui, String network, String account) {
		Press press = Press.none();
		yui.bean(AccountViews.class).show(press.interaction(IReplyCallback.class, MEMBER), network, account);

		return press;
	}

	private static String accounts(String state) {
		if (state == null) return "{\"status\":\"OK\",\"accounts\":[]}";

		return "{\"status\":\"OK\",\"accounts\":[{\"id\":\"" + ACCOUNT + "\",\"name\":\"Mira\"," + state + "}]}";
	}
}
