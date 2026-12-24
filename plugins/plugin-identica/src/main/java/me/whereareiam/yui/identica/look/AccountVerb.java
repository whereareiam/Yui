package me.whereareiam.yui.identica.look;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.identica.message.AccountMessages;
import me.whereareiam.yui.identica.message.GeneratedAccountMessages;
import me.whereareiam.yui.identica.message.GeneratedLoginMessages;
import me.whereareiam.yui.identica.protocol.model.AccountState;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * What a button does with an account, in the order an account shows them.
 */
@Getter
@RequiredArgsConstructor
public enum AccountVerb {
	UNBLOCK("unblock", ButtonStyle.SUCCESS, buttons().unblock(), AccountVerb::blocked),
	KICK("kick", ButtonStyle.SECONDARY, buttons().kick(), account -> !blocked(account) && account.isOnline()),
	CONFIRM_ON("confirm", ButtonStyle.SECONDARY, buttons().confirmation().turnOn(),
			account -> !blocked(account) && !account.isConfirmation() && account.isConfirmationAvailable()),
	CONFIRM_OFF("unconfirm", ButtonStyle.SECONDARY, buttons().confirmation().turnOff(),
			account -> !blocked(account) && account.isConfirmation()),
	NOTICES_ON("notify", ButtonStyle.SECONDARY, buttons().notices().turnOn(), account -> choosesNotices(account) && !account.isNotices()),
	NOTICES_OFF("silence", ButtonStyle.SECONDARY, buttons().notices().turnOff(), account -> choosesNotices(account) && account.isNotices()),
	RESET("reset", ButtonStyle.SECONDARY, buttons().resetPassword(), AccountState::isPasswordReset),
	BLOCK("block", ButtonStyle.DANGER, buttons().block(), account -> !blocked(account)),
	/**
	 * Blocks as {@link #BLOCK}, with a label that needs no account above it.
	 */
	BLOCK_ACCOUNT("block-it", ButtonStyle.DANGER, buttons().blockAccount(), account -> false),
	/**
	 * Blocks as {@link #BLOCK}, below a login that was not the member's.
	 */
	NOT_ME("not-me", ButtonStyle.DANGER, new GeneratedLoginMessages().notice().notMe(), account -> false),
	UNLINK("unlink", ButtonStyle.SECONDARY, buttons().unlink(), account -> true);

	/**
	 * The path of the buttons, short, since a button's id holds its key too.
	 */
	public static final String PATH = "do";

	private final @NotNull String id;
	private final @NotNull ButtonStyle style;
	private final @NotNull Message label;
	/**
	 * Whether it makes sense below an account, as that stands.
	 */
	private final @NotNull Predicate<AccountState> offered;

	/**
	 * @param id a verb as a button's key writes it
	 * @return the verb, or empty for one that is gone
	 */
	public static @NotNull Optional<AccountVerb> of(@NotNull String id) {
		return Arrays.stream(values()).filter(verb -> verb.id.equals(id)).findFirst();
	}

	private static boolean blocked(AccountState account) {
		return account.getBlockedSince() != null;
	}

	// While each login is asked about, a notice of it would only repeat the question.
	private static boolean choosesNotices(AccountState account) {
		return !blocked(account) && !account.isConfirmation();
	}

	private static AccountMessages.Button buttons() {
		return new GeneratedAccountMessages().button();
	}
}
