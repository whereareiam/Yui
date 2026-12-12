package me.whereareiam.yui.api.command;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

/**
 * The messages Discord shows for one command, found by its id: its description, its example and the description of
 * each argument, under {@code commands.<id>} (a plugin's under its id). Each command declares them with
 * {@code @Messages}, with a group per command whose method names are the command's id and arguments in kebab case,
 * so the keys found here exist; a key without a text shows as written in Discord.
 *
 * <pre>{@code
 * @Messages("onboarding.commands")
 * public interface CommandMessages {
 *     Verify verify();                         // onboarding.commands.verify.*
 * }
 *
 * public interface Verify {
 *     @Default("Starts onboarding for a member by hand")
 *     Message description();
 *
 *     @Default("/yui verify @Asuna")
 *     Message example();
 *
 *     Variables variables();
 * }
 *
 * public interface Variables {
 *     @Default("The member to verify")
 *     Message user();                          // onboarding.commands.verify.variables.user
 * }
 *
 * CommandTexts.of("onboarding", "verify").variable("user");
 * }</pre>
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class CommandTexts {
	/**
	 * The owner of Yui's own commands.
	 */
	public static final String CORE = "internal";

	private final String prefix;

	/**
	 * @param owner the provider of the command's definition: {@link #CORE} or a plugin's id
	 * @param id    the command's id in {@code commands.yml}, such as {@code update-check}
	 * @return the messages of the command
	 */
	public static @NotNull CommandTexts of(@NotNull String owner, @NotNull String id) {
		String owned = owner.equals(CORE) ? "" : owner + ".";
		return new CommandTexts(owned + "commands." + id + ".");
	}

	public @NotNull Message description() {
		return Message.of(prefix + "description");
	}

	public @NotNull Message example() {
		return Message.of(prefix + "example");
	}

	/**
	 * @param argument an argument's name in the command's usage
	 * @return the message that describes it
	 */
	public @NotNull Message variable(@NotNull String argument) {
		return Message.of(prefix + "variables." + argument);
	}
}
