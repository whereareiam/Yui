package me.whereareiam.yui.assistant.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Optional;

/**
 * The general tools Assistant itself offers, by the id agents name them with in {@code tools}.
 */
@Getter
@RequiredArgsConstructor
public enum OwnTool {
	/**
	 * {@code assistant:now}: the date and time.
	 */
	NOW("assistant:now", "now"),
	/**
	 * {@code assistant:roll}: dice.
	 */
	ROLL("assistant:roll", "roll"),
	/**
	 * {@code assistant:pick}: one of a list.
	 */
	PICK("assistant:pick", "pick"),
	/**
	 * {@code assistant:member_info}: what Yui knows about a member of the message.
	 */
	MEMBER_INFO("assistant:member_info", "member_info"),
	/**
	 * {@code assistant:react}: an emoji reaction to the message the agent answers.
	 */
	REACT("assistant:react", "react"),
	/**
	 * {@code assistant:version}: Yui's own version.
	 */
	VERSION("assistant:version", "assistant_version"),
	/**
	 * {@code assistant:sticker}: one of the server's stickers with the answer.
	 */
	STICKER("assistant:sticker", "assistant_sticker");

	/**
	 * The id agents name it with.
	 */
	private final @NotNull String id;

	/**
	 * The tool's name, as the model sees it.
	 */
	private final @NotNull String tool;

	/**
	 * The own tool an id names.
	 *
	 * @param id the id, such as {@code assistant:now}
	 * @return the tool, or empty for a tool a plugin offers
	 */
	public static @NotNull Optional<OwnTool> of(@NotNull String id) {
		return Arrays.stream(values()).filter(tool -> tool.id.equals(id)).findFirst();
	}
}
