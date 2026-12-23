package me.whereareiam.yui.assistant.conversation.model.config;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One conversation of a file in {@code conversations/}: where it takes place, how the agent regards the people in it, what
 * was said before, and the messages that are played.
 *
 * <pre>{@code
 * plain-sorry:
 *   channel: general
 *   points: { Kai: -70 }
 *   before:
 *     - "Kai: you are useless"
 *     - "Yui: That is not okay."
 *   chat:
 *     - { by: Kai, says: "sorry", reply: true, answers: true, band: hurt }
 * }</pre>
 */
@Getter
@Setter
public class Conversation {
	/**
	 * The channel, as the agents' {@code channels} name it.
	 */
	private @NotNull String channel = "";

	/**
	 * People's points at the start, by name; 0 for whoever is not named.
	 */
	private @NotNull Map<String, Integer> points = new LinkedHashMap<>();

	/**
	 * How long ago the agent accepted an apology, by the name of who apologised.
	 */
	private @NotNull Map<String, Duration> forgiven = new LinkedHashMap<>();

	/**
	 * What stands in the channel already, as {@code Name: text}, oldest first. It is only read, so it costs no answer.
	 */
	private @NotNull List<String> before = new ArrayList<>();

	/**
	 * The messages that are played, each heard as Yui hears one in Discord.
	 */
	private @NotNull List<Line> chat = new ArrayList<>();
}
