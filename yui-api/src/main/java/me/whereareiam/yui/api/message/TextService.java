package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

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

	/**
	 * Resolves text written in a config, in Yui's default locale: its own words, the values it inserts and the
	 * translated texts it references ({@code {@embeds.primary.footer}}), which see its values.
	 *
	 * <pre>{@code
	 * texts.resolve(Content.of("[{project}] New star added"), Map.of("project", Value.text("whereareiam/Yui")));
	 * }</pre>
	 *
	 * @param content the text
	 * @param values  the values it inserts, by name
	 * @return the text for Discord; a value it inserts that {@code values} lacks shows its name in braces
	 */
	@NotNull String resolve(@NotNull Content content, @NotNull Map<String, ? extends Value> values);

	/**
	 * @return the text as {@link #resolve(Content, Map)} gives it, the texts it references in the reader's locale
	 */
	@NotNull String resolve(@NotNull Content content, @NotNull Map<String, ? extends Value> values, @NotNull DiscordLocale locale);

	/**
	 * @return the text as {@link #resolve(Content, Map)} gives it, without markdown, for an address or a line Discord
	 * shows as it is, such as an embed's author
	 */
	@NotNull String plain(@NotNull Content content, @NotNull Map<String, ? extends Value> values);

	/**
	 * @return the text as {@link #plain(Content, Map)} gives it, the texts it references in the reader's locale
	 */
	@NotNull String plain(@NotNull Content content, @NotNull Map<String, ? extends Value> values, @NotNull DiscordLocale locale);

	/**
	 * @param user a user's id
	 * @return the language {@link #resolve(Message, long)} speaks to them in
	 */
	@NotNull DiscordLocale language(long user);

	/**
	 * @param content text written in a config
	 * @param known   whether the code gives a value of that name
	 * @return what is wrong with it: no message in the syntax, a reference to a text no layer holds, or a value it
	 * inserts that {@code known} does not take; empty when nothing is
	 */
	@NotNull List<String> faults(@NotNull Content content, @NotNull Predicate<String> known);
}
