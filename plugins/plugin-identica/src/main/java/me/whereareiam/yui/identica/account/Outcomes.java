package me.whereareiam.yui.identica.account;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.identica.message.AccountMessages;
import me.whereareiam.yui.identica.message.GeneratedAccountMessages;
import me.whereareiam.yui.identica.message.GeneratedLinkMessages;
import me.whereareiam.yui.identica.message.GeneratedLoginMessages;
import me.whereareiam.yui.identica.message.GeneratedNetworkMessages;
import me.whereareiam.yui.identica.message.LinkMessages;
import me.whereareiam.yui.identica.message.NetworkMessages;
import me.whereareiam.yui.identica.network.NetworkNames;
import me.whereareiam.yui.identica.protocol.ResultStatus;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Tells a member how something ended that did not go as they asked, or is finished in the game.
 */
@Component
@RequiredArgsConstructor
public class Outcomes {
	private static final AccountMessages ACCOUNT = new GeneratedAccountMessages();
	private static final LinkMessages.Problem LINK = new GeneratedLinkMessages().problem();
	private static final NetworkMessages.Problem NETWORK = new GeneratedNetworkMessages().problem();

	private final @NotNull Replies replies;
	private final @NotNull NetworkNames names;

	/**
	 * @param interaction what the member did
	 * @param network     the network that was asked
	 * @param status      how it ended
	 */
	public void tell(@NotNull IReplyCallback interaction, @NotNull String network, @NotNull ResultStatus status) {
		Message text = text(names.of(network), status);
		if (status == ResultStatus.ASK_IN_GAME) replies.info(interaction, text);
		else replies.warning(interaction, text);
	}

	private static Message text(String network, ResultStatus status) {
		return switch (status) {
			case OFFLINE -> NETWORK.offline(network);
			case NO_ANSWER -> NETWORK.noAnswer(network);
			case ASK_IN_GAME -> ACCOUNT.result().finishInGame();
			case UNKNOWN_CODE -> LINK.unknownCode();
			case TOO_MANY_TRIES -> LINK.tooManyTries();
			case ALREADY_LINKED -> LINK.alreadyLinked();
			case TOO_MANY_ACCOUNTS -> LINK.tooManyAccounts();
			case NOT_LINKED -> ACCOUNT.problem().notLinked();
			case CONFIRMATION_ON -> ACCOUNT.problem().confirmationOn();
			case NOT_ONLINE -> ACCOUNT.problem().notOnline();
			case NOT_AVAILABLE, UNKNOWN_ACTION -> ACCOUNT.problem().notAvailable();
			case NOT_WAITING -> new GeneratedLoginMessages().result().expired().description();
			case OK, FAILED -> NETWORK.failed();
		};
	}
}
