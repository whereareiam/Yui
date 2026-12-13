package me.whereareiam.yui.assistant.tool;

import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import me.whereareiam.yui.assistant.model.config.agent.EmojisEntry;
import net.dv8tion.jda.api.entities.emoji.CustomEmoji;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The server's own emojis an agent may write, for one message: it is told their names, and what they show where its
 * {@code emojis.describe} says, and each {@code :name:} it writes of one of them becomes the emoji, animated ones
 * included. A name it does not know stays as written, and so does everything in code.
 */
public final class ServerEmojis implements AgentFeature {
	/**
	 * The most emojis an agent is told of, so the list stays short.
	 */
	static final int MOST = 50;

	private static final Pattern CODE = Pattern.compile("```[\\s\\S]*?```|`[^`\\n]*`");
	private static final Pattern NAME = Pattern.compile("(?<!<)(?<!<a):([A-Za-z0-9_]{2,32}):");

	private final Map<String, CustomEmoji> emojis;
	private final Map<String, String> describe;

	/**
	 * @param server the server's emojis
	 * @param entry  which the agent may write, and what they show
	 */
	public ServerEmojis(@NotNull Collection<? extends CustomEmoji> server, @NotNull EmojisEntry entry) {
		Map<String, CustomEmoji> allowed = new LinkedHashMap<>();
		server.stream()
				.filter(emoji -> entry.getInclude().isEmpty() || entry.getInclude().contains(emoji.getName()))
				.filter(emoji -> !entry.getExclude().contains(emoji.getName()))
				.limit(MOST)
				.forEach(emoji -> allowed.putIfAbsent(emoji.getName(), emoji));
		this.emojis = allowed;
		this.describe = Map.copyOf(entry.getDescribe());
	}

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		if (emojis.isEmpty()) return new Contribution(List.of(), List.of());

		String names = emojis.keySet().stream()
				.map(name -> describe.containsKey(name) ? name + " (" + describe.get(name) + ")" : name)
				.collect(Collectors.joining(", "));

		return new Contribution(List.of("The server's own emojis, which you may use now and then by writing :name: "
				+ "(write no other emoji codes): " + names + "."), List.of());
	}

	/**
	 * An answer with each {@code :name:} of an emoji the agent may write turned into the emoji, outside code.
	 *
	 * @param text the answer
	 * @return the answer as it is posted
	 */
	public @NotNull String written(@NotNull String text) {
		StringBuilder written = new StringBuilder();
		Matcher code = CODE.matcher(text);
		int from = 0;
		while (code.find()) {
			written.append(emojis(text.substring(from, code.start()))).append(code.group());
			from = code.end();
		}

		return written.append(emojis(text.substring(from))).toString();
	}

	private String emojis(String text) {
		return NAME.matcher(text).replaceAll(match -> {
			CustomEmoji emoji = emojis.get(match.group(1));

			return Matcher.quoteReplacement(emoji == null ? match.group() : emoji.getFormatted());
		});
	}
}
