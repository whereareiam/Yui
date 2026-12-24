package me.whereareiam.yui.identica.login;

import me.whereareiam.yui.api.message.RecordingDirectNotes.Note;
import me.whereareiam.yui.identica.FakeInstance;
import me.whereareiam.yui.identica.IdenticaTestbed;
import me.whereareiam.yui.identica.Press;
import me.whereareiam.yui.identica.connection.network.Networks;
import me.whereareiam.yui.identica.protocol.BotAction;
import me.whereareiam.yui.identica.protocol.BotRequest;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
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

/**
 * Tests the direct messages about logins, and the answers to them.
 */
class LoginQuestionsTest {
	private static final String WHO = "\"user\":\"" + MEMBER + "\",\"account\":{\"id\":\"" + ACCOUNT + "\",\"name\":\"Mira\"},"
			+ "\"address\":\"192.0.2.7\"";
	private static final String QUESTION = "{\"type\":\"login.question\",\"question\":\"q-1\"," + WHO
			+ ",\"askedAt\":1797966000000,\"expiresAt\":1797966120000}";
	private static final String ACCOUNTS = "{\"status\":\"OK\",\"accounts\":[{\"id\":\"" + ACCOUNT + "\",\"name\":\"Mira\"}]}";

	private final IdenticaTestbed yui = new IdenticaTestbed();
	private final FakeInstance first = instance("proxy-1", "{\"status\":\"OK\"}");
	private final FakeInstance second = instance("proxy-2", "{\"status\":\"OK\"}");

	@AfterEach
	void close() {
		yui.close();
	}

	@Test
	void aQuestion_ShowsTheFactsAndAWarning() {
		second.tell(QUESTION);
		MessageEmbed embed = note().getEmbeds().getFirst();

		assertEquals("Is this you?", embed.getTitle());
		assertEquals("Someone is logging in as **Mira** with your password.\n\n"
						+ "Press Yes only if you are joining right now. Our team never asks you to.",
				embed.getDescription());
		assertEquals(List.of("192.0.2.7", "Lantern Network", "<t:1797966000:t>, for 2 minutes"),
				embed.getFields().stream().map(MessageEmbed.Field::getValue).toList());
		assertEquals(List.of("Yes, let me in", "No, refuse"), note().getButtons().stream().map(Button::getLabel).toList());
	}

	@Test
	void anAnswer_GoesToTheInstanceThatAsked() {
		second.tell(QUESTION);
		Press press = answer("Yes, let me in");

		assertTrue(!first.asked().contains("login.answer"));
		assertEquals("q-1", second.last().path("question").asText());
		assertTrue(second.last().path("allow").asBoolean());
		assertEquals("Login confirmed", press.embed().getTitle());
		assertEquals(List.of(), press.buttons());
		assertEquals(0, yui.getQuestions().count());
	}

	@Test
	void aRefusedLogin_OffersToProtectTheAccount_WhichTheMessageThenShows() {
		second.tell(QUESTION);
		Press refused = answer("No, refuse");

		assertEquals("Whoever tried this knows the password of **Mira**. Choose a new one.", refused.embed().getDescription());
		assertEquals(List.of("Reset password", "Block the account"), refused.labels());

		Press blocked = Press.button(yui, refused.button("Block the account"), MEMBER, false);
		assertEquals("**Mira** was kicked and nobody can log in now. Choose a new password, then unblock it.",
				blocked.embed().getDescription());
		assertEquals(List.of("Reset password", "Unblock"), blocked.labels());

		assertEquals("Account unblocked", Press.button(yui, blocked.button("Unblock"), MEMBER, false).embed().getTitle());
	}

	@Test
	void aQuestion_CanBeAnsweredAfterARestart() {
		second.tell(QUESTION);
		yui.restart();
		FakeInstance again = instance("proxy-2", "{\"status\":\"OK\"}");

		assertEquals("Login confirmed", answer("Yes, let me in").embed().getTitle());
		assertTrue(again.asked().contains("login.answer"));
	}

	@Test
	void aQuestionRepeatedAfterARestart_IsAskedOnce() {
		second.tell("n-1", QUESTION);
		yui.restart();
		instance("proxy-2", null).tell("n-1", QUESTION);

		assertEquals(1, yui.getNotes().sent().size());
	}

	@Test
	void anAnswerThatIsTooLate_SaysSo() {
		FakeInstance third = instance("proxy-3", "{\"status\":\"NOT_WAITING\"}");
		third.tell(QUESTION);

		assertEquals("No longer waiting", answer("Yes, let me in").embed().getTitle());
		assertEquals("No longer waiting", answer("Yes, let me in").embed().getTitle());
	}

	@Test
	void anAnswerNobodyHeard_CanBeGivenAgain() {
		FakeInstance third = instance("proxy-3", null);
		third.tell(QUESTION);
		Press press = answer("Yes, let me in");
		assertTrue(answer("No, refuse").changedNothing());
		yui.pass(Duration.ofSeconds(10));

		assertTrue(press.changedNothing());
		assertEquals(List.of("warning identica.network.problem.no-answer"), yui.getReplies().recorded());

		third.answering(message -> "{\"status\":\"OK\"}");
		assertEquals("Login confirmed", answer("Yes, let me in").embed().getTitle());
	}

	@Test
	void anotherMember_CannotAnswer() {
		second.tell(QUESTION);
		Press.button(yui, note().getButtons().getFirst(), 5, false);

		assertTrue(!second.asked().contains("login.answer"));
		assertEquals(1, yui.getQuestions().count());
	}

	@Test
	void aQuestionTheNetworkClosed_ShowsThat() {
		second.tell(QUESTION);
		second.tell("{\"type\":\"login.closed\",\"question\":\"q-1\",\"reason\":\"ANSWERED\"}");
		assertEquals("Answered in the game", note().getEmbeds().getFirst().getTitle());
		assertEquals(List.of(), note().getButtons());

		second.tell(QUESTION.replace("q-1", "q-2"));
		second.tell("{\"type\":\"login.closed\",\"question\":\"q-2\",\"reason\":\"LEFT\"}");
		assertEquals("No longer waiting", note().getEmbeds().getFirst().getTitle());
	}

	@Test
	void aQuestionThatExpiredWhileYuiWasAway_ShowsThat() {
		second.tell(QUESTION);
		yui.getClock().add(Duration.ofMinutes(5));
		yui.restart();
		yui.bean(LoginQuestions.class).resume();
		yui.getScheduler().runDue();

		assertEquals("No longer waiting", note().getEmbeds().getFirst().getTitle());
		assertEquals(0, yui.getQuestions().count());
	}

	@Test
	void aQuestionThatReachesNobody_IsSaidToTheInstanceThatAsked() {
		yui.getNotes().unreachable(MEMBER);
		second.tell(QUESTION);

		assertEquals("login.undelivered", second.last().path("type").asText());
		assertEquals("q-1", second.last().path("question").asText());
		assertTrue(!first.asked().contains("login.undelivered"));
		assertEquals(0, yui.getQuestions().count());
	}

	@Test
	void aQuestionThatReachesNobody_IsSaidToNoOther_WhenTheInstanceThatAskedIsGone() {
		yui.bean(Networks.class).tell("lantern", "proxy-3", BotRequest.of(BotAction.LOGIN_UNDELIVERED).with("question", "q-1"));

		assertFalse(first.asked().contains("login.undelivered"));
		assertFalse(second.asked().contains("login.undelivered"));
	}

	@Test
	void aLoginFromANewAddress_StandsOut_AndAKnownOneIsALine() {
		second.tell("{\"type\":\"login.notice\"," + WHO + ",\"newAddress\":true,\"at\":1797966000000}");
		assertEquals("Login from a new address", note().getEmbeds().getFirst().getTitle());
		assertEquals(3, note().getEmbeds().getFirst().getFields().size());

		second.tell("{\"type\":\"login.notice\"," + WHO + ",\"newAddress\":false,\"at\":1797966000000}");
		assertNull(note().getEmbeds().getFirst().getTitle());
		assertEquals("**Mira** logged in on Lantern Network from **192.0.2.7**.", note().getEmbeds().getFirst().getDescription());
	}

	@Test
	void thatWasNotMe_Blocks_AlsoAfterARestart() {
		second.tell("{\"type\":\"login.notice\"," + WHO + ",\"newAddress\":true,\"at\":1797966000000}");
		yui.restart();
		FakeInstance again = instance("proxy-1", "{\"status\":\"OK\"}");
		Press press = Press.button(yui, Press.button(note().getButtons(), "That wasn't me"), MEMBER, false);

		assertTrue(again.asked().contains("account.block"));
		assertFalse(again.asked().contains("account.kick"));
		assertEquals("Account blocked", press.embed().getTitle());
	}

	private Press answer(String label) {
		List<Button> buttons = yui.getNotes().sent().getFirst().getButtons();

		return Press.button(yui, Press.button(buttons, label), MEMBER, false);
	}

	private Note note() {
		return yui.getNotes().sent().getLast();
	}

	private FakeInstance instance(String name, String outcome) {
		return yui.instance(name).answering(message -> switch (message.path("type").asText()) {
			case "account.show" -> ACCOUNTS;
			case "links.list" -> "{\"status\":\"OK\",\"links\":[]}";
			case "login.undelivered" -> null;
			default -> outcome;
		}).start();
	}
}
