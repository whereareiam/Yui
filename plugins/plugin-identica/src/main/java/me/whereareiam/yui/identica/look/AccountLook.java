package me.whereareiam.yui.identica.look;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.identica.config.IdenticaSettings;
import me.whereareiam.yui.identica.config.NetworkSettings;
import me.whereareiam.yui.identica.message.AccountMessages;
import me.whereareiam.yui.identica.message.GeneratedAccountMessages;
import me.whereareiam.yui.identica.message.GeneratedLoginMessages;
import me.whereareiam.yui.identica.network.NetworkNames;
import me.whereareiam.yui.identica.protocol.model.Account;
import me.whereareiam.yui.identica.protocol.model.AccountState;
import me.whereareiam.yui.identica.protocol.model.Result;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import java.util.Map;

/**
 * Shows a member's account: the player's head and a sentence, with what they can do below, and what they did to it.
 */
@Component
@RequiredArgsConstructor
public class AccountLook {
	/**
	 * The path of the button that opens the form for the code, whose key is the network.
	 */
	public static final String ENTER = "enter";
	/**
	 * The path of the menu of several accounts, whose key is the network.
	 */
	public static final String PICK = "pick";

	private static final AccountMessages MESSAGES = new GeneratedAccountMessages();
	private static final int MOST_OPTIONS = 25;

	private final @NotNull IdenticaEmbeds chosen;
	private final @NotNull Embeds embeds;
	private final @NotNull TextService texts;
	private final @NotNull InteractionService interactions;
	private final @NotNull AccountButtons buttons;
	private final @NotNull NetworkNames names;
	private final @NotNull ObjectProvider<IdenticaSettings> settings;
	private final @NotNull Clock clock;

	/**
	 * @param network the account's network
	 * @param account how it stands
	 * @param reader  whose it is
	 * @return the message
	 */
	public @NotNull MessageCreateData account(@NotNull String network, @NotNull AccountState account, long reader) {
		boolean blocked = account.getBlockedSince() != null;
		String head = head(network, account.account());
		EmbedBuilder own = new EmbedBuilder()
				.setTitle(chosen.written(account.getName()))
				.setDescription(texts.resolve(status(account), reader) + (blocked ? "" : "\n" + texts.resolve(logins(account), reader)))
				.setThumbnail(head.isEmpty() ? null : head);
		Map<String, String> values = Map.of("account", account.getName(), "head", head, "network", names.of(network));
		IdenticaEmbeds.Kind kind = blocked ? IdenticaEmbeds.Kind.BLOCKED : IdenticaEmbeds.Kind.OVERVIEW;

		return new MessageCreateBuilder()
				.setEmbeds(chosen.draw(kind, own, values, reader))
				.setComponents(ActionRow.partitionOf(buttons.of(network, account, reader)))
				.build();
	}

	/**
	 * @param network the network
	 * @param reader  a member without an account there
	 * @return the message, with a button for the code
	 */
	public @NotNull MessageCreateData none(@NotNull String network, long reader) {
		return new MessageCreateBuilder()
				.setEmbeds(plain(embeds.primary(), MESSAGES.none().title(), MESSAGES.none().description(), reader))
				.setComponents(ActionRow.of(interactions.createKeyedButton(ButtonStyle.PRIMARY, ENTER, network,
						texts.resolve(MESSAGES.none().button(), reader))))
				.build();
	}

	/**
	 * @param network  the network
	 * @param accounts the member's accounts there
	 * @param reader   the member
	 * @return the message, with a menu of them
	 */
	public @NotNull MessageCreateData pick(@NotNull String network, @NotNull List<AccountState> accounts, long reader) {
		List<SelectOption> options = accounts.stream()
				.limit(MOST_OPTIONS)
				.map(account -> SelectOption.of(account.getName(), account.getId()))
				.toList();

		return new MessageCreateBuilder()
				.setEmbeds(plain(embeds.primary(), MESSAGES.choice().title(), MESSAGES.choice().description(), reader))
				.setComponents(ActionRow.of(interactions.createKeyedStringSelectMenu(PICK, network)
						.setPlaceholder(texts.resolve(MESSAGES.choice().placeholder(), reader))
						.addOptions(options)
						.build()))
				.build();
	}

	/**
	 * @param account the account's name
	 * @param reset   the network's answer with the code
	 * @param reader  the member, the only one who may see it
	 * @return the code to choose a new password with
	 */
	public @NotNull MessageEmbed password(@NotNull String account, @NotNull Result reset, long reader) {
		AccountMessages.Password password = MESSAGES.password();
		String code = String.valueOf(reset.getCode());
		String until = at(reset.getExpiresAt());
		Message command = reset.isNeedsRecoveryCode() ? password.commandWithRecovery() : password.command();
		EmbedBuilder own = new EmbedBuilder()
				.setTitle(texts.resolve(password.title(), reader))
				.setDescription(texts.resolve(password.description(account, until), reader) + "\n\n" + texts.resolve(command, reader))
				.addField(texts.resolve(password.code(), reader), "`" + code + "`", true);

		return chosen.draw(IdenticaEmbeds.Kind.PASSWORD, own, Map.of("account", account, "code", code, "until", until), reader);
	}

	/**
	 * @param network the network
	 * @param account the account, blocked or unblocked from a direct message
	 * @param blocked which of the two
	 * @param reader  the member
	 * @return what the direct message shows after it
	 */
	public @NotNull MessageCreateData protection(@NotNull String network, @NotNull Account account, boolean blocked, long reader) {
		List<AccountVerb> verbs = blocked ? List.of(AccountVerb.RESET, AccountVerb.UNBLOCK) : List.of(AccountVerb.RESET);

		return new MessageCreateBuilder()
				.setEmbeds(blocked ? blocked(network, account, reader) : plain(embeds.success(), MESSAGES.unblocked().title(),
						MESSAGES.unblocked().description(account.getName()), reader))
				.setComponents(ActionRow.of(buttons.of(network, account, verbs, reader)))
				.build();
	}

	/**
	 * @param reader a member who turns login confirmation on
	 * @return a first direct message, which shows that the questions will reach them
	 */
	public @NotNull MessageCreateData introduction(long reader) {
		return MessageCreateData.fromEmbeds(embeds.info()
				.setDescription(texts.resolve(new GeneratedLoginMessages().introduction(), reader))
				.build());
	}

	private MessageEmbed blocked(String network, Account account, long reader) {
		EmbedBuilder own = new EmbedBuilder()
				.setTitle(texts.resolve(MESSAGES.blocked().title(), reader))
				.setDescription(texts.resolve(MESSAGES.blocked().description(account.getName()), reader));
		Map<String, String> values = Map.of(
				"account", account.getName(),
				"head", head(network, account),
				"network", names.of(network)
		);

		return chosen.draw(IdenticaEmbeds.Kind.BLOCKED, own, values, reader);
	}

	private MessageEmbed plain(EmbedBuilder embed, Message title, Message description, long reader) {
		return embed.setTitle(texts.resolve(title, reader)).setDescription(texts.resolve(description, reader)).build();
	}

	private String head(String network, Account account) {
		return settings.getObject().network(network).map(NetworkSettings::getHead).orElse("")
				.replace("{name}", URLEncoder.encode(account.getName(), StandardCharsets.UTF_8))
				.replace("{id}", URLEncoder.encode(account.getId(), StandardCharsets.UTF_8));
	}

	private String at(@Nullable Long millis) {
		return millis == null ? "?" : DiscordTime.at(millis, clock.instant());
	}

	private Message status(AccountState account) {
		AccountMessages.Status status = MESSAGES.overview().status();
		if (account.getBlockedSince() != null) return status.blocked(at(account.getBlockedSince()));
		if (account.isOnline()) return status.online(at(account.getSince()));

		return status.offline(account.getLastSeen() == null ? "none" : DiscordTime.ago(account.getLastSeen()));
	}

	private static Message logins(AccountState account) {
		AccountMessages.Logins logins = MESSAGES.overview().logins();
		if (account.isConfirmation()) return logins.confirmed();

		return account.isNotices() ? logins.noticed() : logins.silent();
	}
}
