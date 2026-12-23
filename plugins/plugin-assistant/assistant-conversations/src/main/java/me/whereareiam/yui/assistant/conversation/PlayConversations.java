package me.whereareiam.yui.assistant.conversation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.parley.provider.anthropic.AnthropicProtocol;
import me.whereareiam.parley.provider.openai.OpenAiProtocol;
import me.whereareiam.parley.provider.typesafe.TypeSafeProtocol;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.assistant.conversation.model.config.Conversation;
import me.whereareiam.yui.assistant.conversation.spending.Budget;
import me.whereareiam.yui.assistant.conversation.spending.CountedChat;
import me.whereareiam.yui.assistant.conversation.spending.CountedJudge;
import me.whereareiam.yui.assistant.conversation.stage.Stage;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plays conversations with real models, which costs tokens: only a person starts it, through the Gradle task
 * {@code conversations}, and no build does. The providers' keys come on standard input, one {@code NAME=value} per line,
 * so they stand in no file, no argument and no environment.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PlayConversations {
	private static final String USAGE = "config=<folder>[,<folder over it>] conversations=<folder> tokens=<the most to spend> "
			+ "[only=<start of a name>,...] [times=<how often each>] [knowledge=<folder>]";

	/**
	 * @param arguments the options, as {@code name=value}
	 * @throws Exception when the run could not be set up
	 */
	public static void main(String[] arguments) throws Exception {
		Map<String, String> options = pairs(Arrays.asList(arguments));
		if (!options.keySet().containsAll(List.of("config", "conversations", "tokens"))) throw new IllegalArgumentException(USAGE);

		Budget budget = new Budget(Long.parseLong(options.get("tokens")));
		Path[] layers = Arrays.stream(options.get("config").split(",")).map(Path::of).toArray(Path[]::new);
		Stage stage = new Stage(ConfigPath.of(layers), Path.of(options.getOrDefault("knowledge", "build/conversations")), keys(), List.of(
				new CountedChat(new AnthropicProtocol(), budget),
				new CountedChat(new OpenAiProtocol(), budget),
				new CountedJudge(new TypeSafeProtocol(), budget)));

		Path folder = Path.of(options.get("conversations"));
		Map<String, Conversation> chosen = chosen(stage.conversations(folder.resolve("conversations")), options.getOrDefault("only", ""));
		PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
		ConversationRun run = new ConversationRun(stage, stage.rules(folder.resolve("rules")), budget, out);
		if (!run.play(chosen, Integer.parseInt(options.getOrDefault("times", "1")))) System.exit(1);
	}

	private static Map<String, Conversation> chosen(Map<String, Conversation> all, String only) {
		List<String> starts = Arrays.asList(only.split(","));
		Map<String, Conversation> chosen = new LinkedHashMap<>(all);
		chosen.keySet().removeIf(name -> starts.stream().noneMatch(name::startsWith));
		if (chosen.isEmpty()) throw new IllegalArgumentException("No conversation starts with " + only + "; there are " + all.keySet());

		return chosen;
	}

	private static Map<String, String> keys() throws IOException {
		BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

		return pairs(input.lines().filter(line -> !line.isBlank()).toList());
	}

	// The message names no line, since a line may hold a key.
	private static Map<String, String> pairs(List<String> lines) {
		Map<String, String> pairs = new HashMap<>();
		for (String line : lines) {
			String[] parts = line.split("=", 2);
			if (parts.length < 2) throw new IllegalArgumentException("Every option and every key is written as name=value");

			pairs.put(parts[0], parts[1]);
		}

		return pairs;
	}
}
