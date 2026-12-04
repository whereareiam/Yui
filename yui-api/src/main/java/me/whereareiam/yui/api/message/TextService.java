package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.model.fluctlight.Fluctlight;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

/**
 * Resolves messages, Yui's and its plugins', in a reader's locale: from the defaults their declarations carry and
 * from {@code messages/<locale>/}, falling back along the reader's chain to English. The result is ready for Discord:
 * the values a message inserts are shown as written, never read as markdown.
 *
 * <p>Messages are declared with Semantica's {@code @Messages}; a plugin's declarations live in its own jar.</p>
 *
 * <pre>{@code
 * @Messages("greeting.commands.hello")
 * public interface HelloMessages {
 *     @Default("Hello {mention}")
 *     Message reply(String mention);
 * }
 *
 * texts.resolve(new GeneratedHelloMessages().reply(member.getAsMention()), member);
 * }</pre>
 */
public interface TextService {
	/**
	 * @param message the message and its values
	 * @param locale  the reader's locale
	 * @return the text for Discord; a message no layer holds shows its key
	 */
	@NotNull String resolve(@NotNull Message message, @NotNull DiscordLocale locale);

	/**
	 * @return the text in the member's primary language
	 */
	@NotNull String resolve(@NotNull Message message, @NotNull Fluctlight reader);

	/**
	 * @return the text in the language of the user with that id, or Yui's default locale when Yui does not know them
	 */
	@NotNull String resolve(@NotNull Message message, long user);

	/**
	 * @return the text in Yui's default locale, as the audit trail is written
	 */
	@NotNull String resolve(@NotNull Message message);

	/**
	 * @return whether a layer holds the message's key, for a text a server may write or leave out, such as a command's
	 * {@code denied}
	 */
	boolean has(@NotNull Message message);
}
