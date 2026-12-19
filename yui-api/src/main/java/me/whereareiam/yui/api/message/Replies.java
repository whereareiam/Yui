package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.embed.Embeds;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;

/**
 * Short answers to a command or a click, in a reply only the one who used it sees: the text resolved in their
 * language, in an embed of its kind from {@link Embeds}. An interaction that was answered or deferred already gets the
 * reply as a follow-up.
 *
 * <pre>{@code
 * if (alreadyOpen(member)) {
 *     replies.warning(event, MESSAGES.already());
 *     return;
 * }
 * }</pre>
 */
public interface Replies {
	/**
	 * @param interaction what is answered
	 * @param text        that something worked
	 */
	void success(@NotNull IReplyCallback interaction, @NotNull Message text);

	/**
	 * @param interaction what is answered
	 * @param text        something the user should know, such as that there is nothing to show
	 */
	void info(@NotNull IReplyCallback interaction, @NotNull Message text);

	/**
	 * @param interaction what is answered
	 * @param text        why it cannot be done, such as a rule the user does not meet
	 */
	void warning(@NotNull IReplyCallback interaction, @NotNull Message text);

	/**
	 * @param interaction what is answered
	 * @param text        that something failed
	 */
	void error(@NotNull IReplyCallback interaction, @NotNull Message text);

	/**
	 * Answers with an embed made by the caller, such as a list, the same way.
	 *
	 * @param interaction what is answered
	 * @param embed       the embed, written in the user's language
	 */
	void show(@NotNull IReplyCallback interaction, @NotNull MessageEmbed embed);
}
