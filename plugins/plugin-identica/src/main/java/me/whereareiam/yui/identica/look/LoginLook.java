package me.whereareiam.yui.identica.look;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.identica.entity.LoginQuestionEntity;
import me.whereareiam.yui.identica.message.GeneratedLoginMessages;
import me.whereareiam.yui.identica.message.LoginMessages;
import me.whereareiam.yui.identica.network.NetworkNames;
import me.whereareiam.yui.identica.protocol.model.Account;
import me.whereareiam.yui.identica.protocol.model.LoginNotice;
import me.whereareiam.yui.identica.protocol.model.LoginQuestion;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Shows the direct messages about logins.
 */
@Component
@RequiredArgsConstructor
public class LoginLook {
	/**
	 * The path of the buttons of a question.
	 */
	public static final String ANSWER = "answer";
	/**
	 * What the key of the button Yes starts with, before the question's id.
	 */
	public static final String YES = "yes.";
	/**
	 * What the key of the button No starts with, before the question's id.
	 */
	public static final String NO = "no.";

	private static final LoginMessages MESSAGES = new GeneratedLoginMessages();
	private static final List<AccountVerb> PROTECTION = List.of(AccountVerb.RESET, AccountVerb.BLOCK_ACCOUNT);
	private static final String UNKNOWN = "–";

	private final @NotNull IdenticaEmbeds chosen;
	private final @NotNull Embeds embeds;
	private final @NotNull TextService texts;
	private final @NotNull InteractionService interactions;
	private final @NotNull AccountButtons buttons;
	private final @NotNull NetworkNames names;
	private final @NotNull Clock clock;

	/**
	 * @param network  the network that asks
	 * @param question what it asks
	 * @param id       the question's id at Yui, which its buttons carry
	 * @return the question
	 */
	public @NotNull MessageCreateData question(@NotNull String network, @NotNull LoginQuestion question, @NotNull String id) {
		long reader = question.getUser();
		Duration open = Duration.ofMillis(question.getExpiresAt() - question.getAskedAt());
		int minutes = Math.toIntExact(Math.max(1, Math.ceilDiv(open.toMillis(), Duration.ofMinutes(1).toMillis())));

		String account = question.getAccount().getName();
		String address = known(question.getAddress());
		String asked = DiscordTime.at(question.getAskedAt(), clock.instant());

		LoginMessages.Field fields = MESSAGES.question().field();
		EmbedBuilder own = new EmbedBuilder()
				.setTitle(texts.resolve(MESSAGES.question().title(), reader))
				.setDescription(texts.resolve(MESSAGES.question().description(account), reader))
				.addField(texts.resolve(fields.address(), reader), address, true)
				.addField(texts.resolve(fields.server(), reader), chosen.written(names.of(network)), true)
				.addField(texts.resolve(fields.asked(), reader), texts.resolve(fields.time(asked, minutes), reader), true);
		Map<String, String> values = Map.of("account", account, "address", address, "network", names.of(network), "asked", asked);

		return new MessageCreateBuilder()
				.setEmbeds(chosen.draw(IdenticaEmbeds.Kind.QUESTION, own, values, reader))
				.setComponents(ActionRow.of(
						interactions.createKeyedButton(ButtonStyle.SUCCESS, ANSWER, YES + id,
								texts.resolve(MESSAGES.question().answer().yes(), reader)),
						interactions.createKeyedButton(ButtonStyle.DANGER, ANSWER, NO + id,
								texts.resolve(MESSAGES.question().answer().no(), reader))))
				.build();
	}

	/**
	 * @param question a question the member answered
	 * @param allowed  whether they let the login in
	 * @return what the question shows then; a refused login offers to protect the account
	 */
	public @NotNull MessageEditData answered(@NotNull LoginQuestionEntity question, boolean allowed) {
		long reader = question.getUserId();
		Account account = new Account(question.getAccount().getId(), question.getAccount().getName());
		String at = DiscordTime.at(clock.millis(), clock.instant());
		Map<String, String> values = Map.of("account", account.getName(), "network", names.of(question.getNetwork()), "at", at);
		LoginMessages.Result result = MESSAGES.result();
		if (allowed) return edit(chosen.draw(IdenticaEmbeds.Kind.CONFIRMED,
				own(result.confirmed().title(), result.confirmed().description(account.getName(), at), reader), values, reader));

		EmbedBuilder own = own(result.refused().title(), result.refused().description(account.getName()), reader);
		MessageCreateData refused = new MessageCreateBuilder()
				.setEmbeds(chosen.draw(IdenticaEmbeds.Kind.REFUSED, own, values, reader))
				.setComponents(ActionRow.of(buttons.of(question.getNetwork(), account, PROTECTION, reader)))
				.build();

		return MessageEditData.fromCreateData(refused);
	}

	/**
	 * @param reader who was asked
	 * @return what a question shows that was answered in the game
	 */
	public @NotNull MessageEditData elsewhere(long reader) {
		LoginMessages.Elsewhere elsewhere = MESSAGES.result().elsewhere();

		return edit(fill(embeds.info(), elsewhere.title(), elsewhere.description(), reader).build());
	}

	/**
	 * @param reader who was asked
	 * @return what a question shows that nobody waits for any more
	 */
	public @NotNull MessageEditData expired(long reader) {
		LoginMessages.Expired expired = MESSAGES.result().expired();

		return edit(fill(embeds.warning(), expired.title(), expired.description(), reader).build());
	}

	/**
	 * @param network where the account logged in
	 * @param login   the login
	 * @return the notice, one line for an address the member used before
	 */
	public @NotNull MessageCreateData notice(@NotNull String network, @NotNull LoginNotice login) {
		long reader = login.getUser();

		return new MessageCreateBuilder()
				.setEmbeds(login.isNewAddress() ? fresh(network, login, reader) : used(network, login, reader))
				.setComponents(ActionRow.of(buttons.of(network, login.getAccount(), List.of(AccountVerb.NOT_ME), reader)))
				.build();
	}

	private MessageEmbed fresh(String network, LoginNotice login, long reader) {
		LoginMessages.NewAddress text = MESSAGES.notice().newAddress();
		LoginMessages.Field fields = MESSAGES.question().field();

		return fill(embeds.warning(), text.title(), text.description(login.getAccount().getName()), reader)
				.addField(texts.resolve(fields.address(), reader), known(login.getAddress()), true)
				.addField(texts.resolve(fields.server(), reader), chosen.written(names.of(network)), true)
				.addField(texts.resolve(text.time(), reader), DiscordTime.at(login.getAt(), clock.instant()), true)
				.build();
	}

	private MessageEmbed used(String network, LoginNotice login, long reader) {
		Message line = MESSAGES.notice().knownAddress()
				.description(login.getAccount().getName(), names.of(network), known(login.getAddress()));

		return embeds.primary().setDescription(texts.resolve(line, reader)).setTimestamp(null).build();
	}

	private EmbedBuilder own(Message title, Message description, long reader) {
		return fill(new EmbedBuilder(), title, description, reader);
	}

	private EmbedBuilder fill(EmbedBuilder embed, Message title, Message description, long reader) {
		return embed.setTitle(texts.resolve(title, reader)).setDescription(texts.resolve(description, reader));
	}

	// It replaces the message's buttons too, with none.
	private static MessageEditData edit(MessageEmbed embed) {
		return MessageEditData.fromCreateData(new MessageCreateBuilder().setEmbeds(embed).build());
	}

	private static String known(@Nullable String text) {
		return text == null || text.isBlank() ? UNKNOWN : text;
	}
}
