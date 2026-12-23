package me.whereareiam.yui.assistant.conversation.model;

import lombok.Value;
import me.whereareiam.yui.assistant.conversation.model.config.Line;
import me.whereareiam.yui.assistant.conversation.model.config.Rules;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A message that was played, and what Yui did.
 */
@Value
public class Played {
	@NotNull Line line;

	/**
	 * What she wrote.
	 */
	@NotNull List<String> said;

	/**
	 * The emojis she reacted with.
	 */
	@NotNull List<String> reactions;

	/**
	 * The band its writer is in afterwards, when she has a standing.
	 */
	@Nullable String band;

	/**
	 * Creates what was played.
	 *
	 * @param line      the message
	 * @param said      what she wrote
	 * @param reactions the emojis she reacted with
	 * @param band      the band its writer is in afterwards, when she has a standing
	 */
	public Played(@NotNull Line line, @NotNull List<String> said, @NotNull List<String> reactions, @Nullable String band) {
		this.line = line;
		this.said = List.copyOf(said);
		this.reactions = List.copyOf(reactions);
		this.band = band;
	}

	/**
	 * What is not as the line and the rules expect.
	 *
	 * @param rules what counts for every conversation
	 * @return the problems
	 */
	public @NotNull List<String> problems(@NotNull Rules rules) {
		List<String> problems = new ArrayList<>();
		Boolean answers = line.getAnswers();
		if (answers != null && answers == said.isEmpty()) problems.add(answers ? "she stayed silent" : "she should stay silent");
		if (line.getBand() != null && !line.getBand().equals(band)) problems.add("the band is " + band + ", not " + line.getBand());

		if (answers == null || answers)
			line.getHas().stream().filter(pattern -> !holds(pattern)).forEach(pattern -> problems.add("it does not hold: " + pattern));
		line.getLacks().stream().filter(this::holds).forEach(pattern -> problems.add("it holds: " + pattern));
		rules.getNever().stream().filter(this::holds).forEach(pattern -> problems.add("it holds what no answer may: " + pattern));

		return problems;
	}

	/**
	 * Whether what she wrote holds a pattern.
	 *
	 * @param pattern the pattern
	 * @return whether it does, upper and lower case alike
	 */
	public boolean holds(@NotNull String pattern) {
		return Pattern.compile(pattern, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CHARACTER_CLASS | Pattern.MULTILINE)
				.matcher(String.join("\n", said))
				.find();
	}
}
