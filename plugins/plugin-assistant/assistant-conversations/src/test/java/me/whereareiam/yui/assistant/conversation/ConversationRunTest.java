package me.whereareiam.yui.assistant.conversation;

import me.whereareiam.parley.testing.ScriptedModel;
import me.whereareiam.parley.testing.ScriptedProtocol;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.assistant.conversation.spending.Budget;
import me.whereareiam.yui.assistant.conversation.spending.CountedChat;
import me.whereareiam.yui.assistant.conversation.stage.Stage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConversationRunTest {
	private static final String AGENT = """
			chatty:
			  mode: chat
			  channels: [general]
			  chain: answers
			  scope: channel
			  history: 10
			  history-age: 15m
			  instructions: Talk.
			  listen-judge: { judge: cheap, threshold: 0.5 }
			  considers: [ { assistant:words: { words: [yui] } } ]
			""";

	/**
	 * Added to the agent where its regard for people matters, since its judge is then asked about each message.
	 */
	private static final String STANDING = """
			  standing:
			    judge: cheap
			    grudges: { fade: 5, forgiven: hurt, forgive-every: 1d }
			    bands:
			      - { name: angry, up-to: -50, instruction: "Be cool." }
			      - { name: hurt, up-to: -15, instruction: "Be careful." }
			      - { name: neutral, up-to: 100, instruction: "Be friendly." }
			""";

	private final ScriptedProtocol protocol = new ScriptedProtocol();
	private final ScriptedModel answers = protocol.model("fake", "answers");
	private final ScriptedModel judge = protocol.model("fake", "judge");
	private final ByteArrayOutputStream printed = new ByteArrayOutputStream();

	@TempDir
	private Path folder;

	@BeforeEach
	void setUp() throws IOException {
		write("assistant/settings.yml", """
				providers: { fake: { protocol: scripted, key: "${FAKE_KEY}" } }
				chains: { answers: [fake/answers], judge: [fake/judge] }
				judges: { cheap: { chain: judge } }
				""");
		write("assistant/agents/chat.yml", AGENT);
		write("rules.yml", """
				at: "2026-11-18T15:00:00Z"
				commands: { migrate: Moves a plugin's settings }
				never: ["behind the scenes"]
				""");
	}

	@Test
	void anAnswerAsExpected_Passes() throws Exception {
		conversation("""
				hello:
				  channel: general
				  before: ["Ann: morning all", "Yui: Good morning!"]
				  chat:
				    - { by: Ann, says: "@Yui hi", answers: true, has: ["hello ann"] }
				""");
		answers.says("Hello Ann!", 100, 10);

		assertTrue(play(1000), this::output);
		assertTrue(output().contains("Spent 110 of at most 1000 tokens"), this::output);
		String request = answers.requests().getFirst().messages().toString();
		assertTrue(request.contains("Good morning!"), request);
		assertTrue(request.contains("/migrate: Moves a plugin's settings"), request);
	}

	@Test
	void aModelOfAChain_GetsTheRoomItsThinkingSays() throws Exception {
		write("assistant/agents/chat.yml", AGENT);
		conversation("""
				hello:
				  channel: general
				  chat:
				    - { by: Ann, says: "@Yui hi", answers: true }
				""");
		Map<String, Integer> mosts = Map.of("off", 400, "\"off\"", 400, "{ effort: off }", 400,
				"{ effort: low, room: 100 }", 500, "low", 4496);
		for (Map.Entry<String, Integer> most : mosts.entrySet()) {
			write("assistant/settings.yml", """
					providers: { fake: { protocol: scripted, key: "${FAKE_KEY}" } }
					chains: { answers: [ { model: fake/answers, thinking: %s } ], judge: [fake/judge] }
					judges: { cheap: { chain: judge } }
					""".formatted(most.getKey()));
			answers.says("Hello Ann!");

			assertTrue(play(100_000), this::output);
			assertEquals(most.getValue(), answers.requests().getLast().maxOutputTokens(), most.getKey());
		}
	}

	@Test
	void anUnknownEffort_IsRefusedWithTheOnesThereAre() throws Exception {
		write("assistant/settings.yml", """
				providers: { fake: { protocol: scripted, key: "${FAKE_KEY}" } }
				chains: { answers: [ { model: fake/answers, thinking: lots } ] }
				""");
		conversation("hello: { channel: general, chat: [] }");

		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, () -> play(1000));
		assertTrue(refused.getMessage().contains("There is no effort 'lots'; the efforts are [default, off,"), refused.getMessage());
	}

	@Test
	void whatIsNotAsExpected_FailsAndIsNamed() throws Exception {
		conversation("""
				quiet:
				  channel: general
				  chat:
				    - { by: Ann, says: "@Yui hi", answers: false }
				    - { by: Ann, says: "again", reply: true, lacks: ["scenes"] }
				""");
		answers.says("Hi!").says("I work behind the scenes.");

		assertFalse(play(1000));
		assertTrue(output().contains("she should stay silent"), this::output);
		assertTrue(output().contains("it holds: scenes"), this::output);
		assertTrue(output().contains("it holds what no answer may: behind the scenes"), this::output);
	}

	@Test
	void sheHearsWhatIsNotForHer_ThroughHerJudge() throws Exception {
		conversation("""
				side-talk:
				  channel: general
				  before: ["Ann: @Yui morning", "Yui: Good morning!"]
				  chat:
				    - { by: Ann, says: "Ben, are you there?", answers: false }
				""");
		judge.says("no");

		assertTrue(play(1000), this::output);
		assertEquals(1, judge.requests().size());
		assertEquals(List.of(), answers.requests());
	}

	@Test
	void anApology_MovesTheBandTheConversationBeganWith() throws Exception {
		write("assistant/agents/chat.yml", AGENT + STANDING);
		conversation("""
				sorry:
				  channel: general
				  points: { Kai: -70 }
				  chat:
				    - { by: Kai, says: "@Yui hey", band: angry }
				    - { by: Kai, says: "@Yui I am sorry", band: hurt }
				sorry-again:
				  channel: general
				  points: { Kai: -70 }
				  forgiven: { Kai: 1h }
				  chat:
				    - { by: Kai, says: "@Yui hey", band: angry }
				""");
		// Hostile, an apology, kind; the first yes ends the questions.
		judge.says("no").says("no").says("no").says("no").says("yes");
		answers.says("Yes?").says("Thank you.");

		assertTrue(play(1000, "talk/sorry"), this::output);
		assertTrue(answers.requests().getLast().toString().contains("you forgive them"));

		judge.says("no").says("no");
		answers.says("Yes?");
		assertTrue(play(1000, "talk/sorry-again"), this::output);
		assertTrue(answers.requests().getLast().toString().contains("You forgave them only recently"));
	}

	@Test
	void onceTheTokensAreSpent_NothingFurtherIsAskedAndTheRunDoesNotPass() throws Exception {
		conversation("""
				long:
				  channel: general
				  chat:
				    - { by: Ann, says: "@Yui one" }
				    - { by: Ann, says: "@Yui two" }
				""");
		answers.says("One.", 90, 10);

		assertFalse(play(100));
		assertTrue(output().contains("Spent 100 of at most 100 tokens"), this::output);
		assertEquals(1, answers.requests().size());
		assertTrue(output().contains("1 were not played to the end"), this::output);
	}

	@Test
	void anAnswerCutShortByTheTokens_EndsTheConversationNotTheRun() throws Exception {
		conversation("""
				cut-short:
				  channel: general
				  before: ["Ann: @Yui morning"]
				  chat:
				    - { by: Ann, says: "and you?" }
				""");
		judge.says("yes", 100, 1);

		assertFalse(play(100));
		assertEquals(List.of(), answers.requests());
		assertTrue(output().contains("1 were not played to the end"), this::output);
	}

	@Test
	void aRequestThatFails_FailsTheRun() throws Exception {
		conversation("""
				broken:
				  channel: general
				  chat:
				    - { by: Ann, says: "@Yui hi" }
				""");
		answers.fails(500, "down");

		assertFalse(play(1000));
		assertTrue(output().contains("a request failed"), this::output);
	}

	@Test
	void aKeyThatWasNotGiven_IsNamed() {
		IllegalArgumentException missing = assertThrows(IllegalArgumentException.class, () -> stage(new Budget(1), Map.of()));

		assertEquals("The provider fake needs the key FAKE_KEY", missing.getMessage());
	}

	private boolean play(long tokens) throws Exception {
		return play(tokens, "talk/");
	}

	private boolean play(long tokens, String name) throws Exception {
		Budget budget = new Budget(tokens);
		Stage stage = stage(budget, Map.of("FAKE_KEY", "none"));
		var conversations = stage.conversations(folder.resolve("conversations"));
		if (!name.endsWith("/")) conversations.keySet().retainAll(List.of(name));

		PrintStream out = new PrintStream(printed, true, StandardCharsets.UTF_8);

		return new ConversationRun(stage, stage.rules(folder.resolve("rules")), budget, out).play(conversations, 1);
	}

	private Stage stage(Budget budget, Map<String, String> keys) {
		return new Stage(ConfigPath.of(folder.resolve("assistant")), folder.resolve("data"), keys,
				List.of(new CountedChat(protocol, budget)));
	}

	private String output() {
		return printed.toString(StandardCharsets.UTF_8);
	}

	private void conversation(String text) throws IOException {
		write("conversations/talk.yml", text);
	}

	private void write(String file, String text) throws IOException {
		Path path = folder.resolve(file);
		Files.createDirectories(path.getParent());
		Files.writeString(path, text);
	}
}
