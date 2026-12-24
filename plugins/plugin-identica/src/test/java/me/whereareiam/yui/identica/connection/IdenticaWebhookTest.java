package me.whereareiam.yui.identica.connection;

import me.whereareiam.yui.api.web.WebhookAnswer;
import me.whereareiam.yui.api.web.WebhookRequest;
import me.whereareiam.yui.identica.FakeInstance;
import me.whereareiam.yui.identica.IdenticaTestbed;
import me.whereareiam.yui.identica.connection.network.Networks;
import me.whereareiam.yui.identica.protocol.BotAction;
import me.whereareiam.yui.identica.protocol.BotRequest;
import me.whereareiam.yui.identica.protocol.ResultStatus;
import me.whereareiam.yui.identica.protocol.model.Result;
import me.whereareiam.yui.identica.protocol.signature.Direction;
import me.whereareiam.yui.identica.protocol.signature.NetworkSignature;
import me.whereareiam.yui.identica.protocol.signature.Stamp;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests how instances connect, wait and are answered, and what is refused.
 */
class IdenticaWebhookTest {
	private static final String OTHER_KEY = "ICEiIyQlJicoKSorLC0uLzAxMjM0NTY3ODk6Ozw9Pj8";
	private static final String NOTICE = """
			{"type":"login.notice","user":"%d","account":{"id":"a","name":"Mira"},\
			"address":"192.0.2.7","newAddress":true,"at":1797966000000}
			""".formatted(IdenticaTestbed.MEMBER);

	private final IdenticaTestbed yui = IdenticaTestbed.quiet("""
			networks:
			  lantern:
			    key: %s
			  harbour:
			    key: %s
			""".formatted(IdenticaTestbed.KEY, OTHER_KEY));

	@AfterEach
	void close() {
		yui.close();
	}

	@Test
	void aRequest_IsHeld_UntilTheInstanceWaitedLongEnough() {
		FakeInstance proxy = yui.instance("proxy-1").start();

		yui.pass(Duration.ofSeconds(24));
		assertTrue(proxy.isHeld());

		yui.pass(Duration.ofSeconds(1));
		assertFalse(proxy.isHeld());
	}

	@Test
	void aHeldRequest_IsAnsweredAtOnce_WhenYuiHasSomethingToAsk() {
		FakeInstance proxy = yui.instance("proxy-1").answering(message -> "{\"status\":\"OK\"}").start();

		assertEquals(ResultStatus.OK, ask(BotAction.ACCOUNT_UNBLOCK).join().getStatus());
		assertEquals(List.of("account.unblock"), proxy.asked());
		assertTrue(proxy.isHeld());
	}

	@Test
	void everyHeldRequest_IsAnswered_WhenYuiStops() {
		CompletableFuture<WebhookAnswer> held = held(yui.instance("proxy-1"));

		yui.restart();

		assertEquals(200, held.join().getStatus());
	}

	@Test
	void aSecondRequestOfAnInstance_TakesThePlaceOfTheOneHeld() {
		FakeInstance proxy = yui.instance("proxy-1");
		CompletableFuture<WebhookAnswer> first = held(proxy);
		CompletableFuture<WebhookAnswer> second = held(proxy);

		assertTrue(first.isDone());
		assertFalse(second.isDone());
	}

	@Test
	void aMessage_IsRepeated_UntilTheInstanceTookIt() {
		FakeInstance proxy = yui.instance("proxy-1");
		held(proxy);
		ask(BotAction.ACCOUNT_UNBLOCK);

		String again = new String(held(proxy).join().getBody(), StandardCharsets.UTF_8);
		String id = again.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");

		assertTrue(again.contains("account.unblock"));
		assertFalse(proxy.send(proxy.body(25, List.of(id), List.of())).isDone());
	}

	@Test
	void aRequestThatOnlyBringsMessages_IsGivenNone() {
		FakeInstance proxy = yui.instance("proxy-1");
		proxy.send(proxy.body(0, List.of(), List.of()));
		ask(BotAction.ACCOUNT_UNBLOCK);

		String answer = new String(proxy.send(proxy.body(0, List.of(), List.of())).join().getBody(), StandardCharsets.UTF_8);

		assertEquals("{\"version\":1,\"received\":[],\"messages\":[]}", answer);
	}

	@Test
	void aNetwork_IsOnline_ForAWhileAfterItsLastRequest_AndThenOffline() {
		held(yui.instance("proxy-1"));
		yui.pass(Duration.ofSeconds(25));

		yui.pass(Duration.ofSeconds(14));
		assertFalse(ask(BotAction.ACCOUNT_UNBLOCK).isDone());

		yui.pass(Duration.ofSeconds(1));
		assertEquals(ResultStatus.OFFLINE, ask(BotAction.ACCOUNT_UNBLOCK).join().getStatus());
	}

	@Test
	void anInstanceThatStaysSilent_IsGivenUpAfterTenSeconds_AndDoesNotHearOfItLater() {
		FakeInstance proxy = yui.instance("proxy-1");
		held(proxy);
		yui.pass(Duration.ofSeconds(25));
		CompletableFuture<Result> asked = ask(BotAction.ACCOUNT_KICK);

		yui.pass(Duration.ofSeconds(10));

		assertEquals(ResultStatus.NO_ANSWER, asked.join().getStatus());
		assertFalse(held(proxy).isDone());
	}

	@Test
	void anInstanceThatStartedAgain_ReplacesTheOneBefore_WithItsMessages() {
		CompletableFuture<WebhookAnswer> before = held(yui.instance("proxy-1").answering(message -> null));
		CompletableFuture<Result> asked = ask(BotAction.ACCOUNT_UNBLOCK);
		assertTrue(before.isDone());

		CompletableFuture<WebhookAnswer> after = held(yui.instance("proxy-1"));

		assertEquals(ResultStatus.NO_ANSWER, asked.join().getStatus());
		assertFalse(after.isDone());
	}

	@Test
	void whatEveryInstanceHasToHear_ReachesEach_WithAnIdOfItsOwn() {
		FakeInstance first = yui.instance("proxy-1").answering(message -> "{\"status\":\"NOT_ONLINE\"}").start();
		FakeInstance second = yui.instance("proxy-2").answering(message -> "{\"status\":\"OK\"}").start();

		assertEquals(ResultStatus.OK, ask(BotAction.ACCOUNT_KICK).join().getStatus());
		assertEquals(List.of("account.kick"), first.asked());
		assertEquals(List.of("account.kick"), second.asked());
		assertFalse(first.last().path("id").equals(second.last().path("id")));
	}

	@Test
	void anythingElse_GoesToOneInstance() {
		FakeInstance first = yui.instance("proxy-1").answering(message -> "{\"status\":\"OK\"}").start();
		FakeInstance second = yui.instance("proxy-2").answering(message -> "{\"status\":\"OK\"}").start();

		ask(BotAction.PASSWORD_RESET).join();

		assertEquals(1, first.asked().size() + second.asked().size());
	}

	@Test
	void theBestAnswerCounts_WhenAnInstanceStaysSilent() {
		yui.instance("proxy-1").answering(message -> "{\"status\":\"ASK_IN_GAME\"}").start();
		yui.instance("proxy-2").start();
		yui.instance("proxy-3").answering(message -> "{\"status\":\"NOT_ONLINE\"}").start();

		CompletableFuture<Result> asked = ask(BotAction.CONFIRMATION_SET);
		assertFalse(asked.isDone());
		yui.pass(Duration.ofSeconds(10));

		assertEquals(ResultStatus.ASK_IN_GAME, asked.join().getStatus());
	}

	@Test
	void anAccount_IsOnline_WhenAnyInstanceSaysSo() {
		yui.instance("proxy-1").answering(message -> accounts("\"online\":false,\"lastSeen\":5")).start();
		yui.instance("proxy-2").answering(message -> accounts("\"online\":true,\"since\":9")).start();

		Result result = ask(BotAction.ACCOUNT_SHOW).join();

		assertEquals(1, result.getAccounts().size());
		assertTrue(result.getAccounts().getFirst().isOnline());
		assertEquals(9, result.getAccounts().getFirst().getSince());
	}

	@Test
	void anAnswerOfAnotherNetwork_IsNoAnswer() {
		FakeInstance lantern = yui.instance("proxy-1").start();
		FakeInstance harbour = yui.instance("harbour", OTHER_KEY, "proxy-1").start();
		CompletableFuture<Result> asked = ask(BotAction.ACCOUNT_UNBLOCK);

		harbour.tell("{\"type\":\"result\",\"request\":\"" + lantern.last().path("id").asText() + "\",\"status\":\"OK\"}");

		assertFalse(asked.isDone());
		assertEquals(List.of(), harbour.asked());
	}

	@Test
	void aMessage_IsHandledOnce_HoweverOftenItComes() {
		FakeInstance proxy = yui.instance("proxy-1");

		assertEquals(List.of("n-1"), proxy.tell("n-1", NOTICE));
		assertEquals(List.of("n-1"), proxy.tell("n-1", NOTICE));

		assertEquals(1, yui.getNotes().sent().size());
	}

	@Test
	void aMessageYuiCannotUse_IsTaken_AndSpoilsNoneBesideIt() {
		FakeInstance proxy = yui.instance("proxy-1");

		assertEquals(List.of("n-1"), proxy.tell("n-1", "{\"type\":\"something.new\",\"more\":1}"));
		assertEquals(List.of("n-2"), proxy.tell("n-2", "{\"type\":\"login.notice\"}"));
		proxy.tell("n-3", NOTICE);

		assertEquals(1, yui.getNotes().sent().size());
	}

	@Test
	void aRequestSentAgain_IsRefused() {
		WebhookRequest request = signed(IdenticaTestbed.KEY, "lantern", yui.getClock().millis());

		assertEquals(200, status(request));
		assertEquals(401, status(request));
	}

	@Test
	void aRequestSentAgainAfterARestart_IsRefused_AndAProxyBehindWaitsForItsClock() {
		WebhookRequest request = signed(IdenticaTestbed.KEY, "lantern", yui.getClock().millis());
		assertEquals(200, status(request));

		yui.getClock().add(Duration.ofSeconds(30));
		yui.restart();
		assertEquals(401, status(request));

		long behind = Duration.ofSeconds(20).toMillis();
		assertEquals(401, status(signed(IdenticaTestbed.KEY, "lantern", yui.getClock().millis() - behind)));
		yui.getClock().add(Duration.ofSeconds(20));
		assertEquals(200, status(signed(IdenticaTestbed.KEY, "lantern", yui.getClock().millis() - behind)));
	}

	@Test
	void anotherNetworksKey_AnUnknownNetwork_AndAnOldRequest_AreRefused() {
		yui.getClock().add(Duration.ofMinutes(10));
		long now = yui.getClock().millis();

		assertEquals(401, status(signed(OTHER_KEY, "lantern", now)));
		assertEquals(401, status(signed(IdenticaTestbed.KEY, "elsewhere", now)));
		assertEquals(401, status(signed(IdenticaTestbed.KEY, "lantern", now - Duration.ofMinutes(5).toMillis() - 1)));
		assertEquals(401, status(signed(IdenticaTestbed.KEY, "lantern", now + Duration.ofMinutes(5).toMillis() + 1)));
		assertEquals(401, status(new WebhookRequest(Map.of(), new byte[0])));
	}

	@Test
	void twoServers_KnowNothingOfEachOther() {
		try (IdenticaTestbed other = IdenticaTestbed.quiet("networks: { lantern: { key: " + OTHER_KEY + " } }")) {
			yui.instance("proxy-1").answering(message -> "{\"status\":\"OK\"}").start();
			WebhookRequest request = signed(IdenticaTestbed.KEY, "lantern", yui.getClock().millis());

			assertEquals(401, other.webhook().respond(request).toCompletableFuture().join().getStatus());
			assertEquals(ResultStatus.OFFLINE, other.bean(Networks.class)
					.ask("lantern", BotRequest.of(BotAction.ACCOUNT_SHOW, 1)).join().getStatus());
		}
	}

	@Test
	void whatIsNoExchange_IsRefusedWithItsStatus() {
		FakeInstance proxy = yui.instance("proxy-1");

		assertEquals(400, proxy.send("no json").join().getStatus());
		assertEquals(400, proxy.send("{\"version\":1}").join().getStatus());
		assertEquals(426, proxy.send("{\"version\":2,\"networkName\":\"Lantern\",\"instance\":\"a\",\"run\":\"b\"}").join().getStatus());
	}

	private CompletableFuture<Result> ask(BotAction action) {
		return yui.bean(Networks.class).ask("lantern", BotRequest.of(action, IdenticaTestbed.MEMBER));
	}

	private int status(WebhookRequest request) {
		return yui.webhook().respond(request).toCompletableFuture().join().getStatus();
	}

	private static CompletableFuture<WebhookAnswer> held(FakeInstance instance) {
		return instance.send(instance.body(25, List.of(), List.of()));
	}

	private static String accounts(String state) {
		return "{\"status\":\"OK\",\"accounts\":[{\"id\":\"a\",\"name\":\"Mira\"," + state + "}]}";
	}

	private static WebhookRequest signed(String key, String network, long time) {
		byte[] body = """
				{"version":1,"networkName":"Lantern","instance":"proxy-1","run":"r","wait":0}""".getBytes(StandardCharsets.UTF_8);
		Stamp stamp = new Stamp(network, time, "nonce-" + time);
		String signature = NetworkSignature.sign(IdenticaTestbed.key(key), Direction.REQUEST, stamp, body);

		return new WebhookRequest(Map.of(
				Headers.NETWORK, List.of(network),
				Headers.TIME, List.of(Long.toString(time)),
				Headers.NONCE, List.of(stamp.getNonce()),
				Headers.SIGNATURE, List.of(signature)
		), body);
	}
}
