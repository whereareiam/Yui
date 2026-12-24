package me.whereareiam.yui.identica.look;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.identica.protocol.model.Account;
import me.whereareiam.yui.identica.protocol.model.AccountState;
import net.dv8tion.jda.api.components.buttons.Button;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * Makes the buttons that do something with an account. Each carries its verb, network and account, so that it works
 * after a restart too.
 */
@Component
@RequiredArgsConstructor
public class AccountButtons {
	private final @NotNull InteractionService interactions;
	private final @NotNull TextService texts;

	/**
	 * @param network the account's network
	 * @param account how it stands
	 * @param reader  whose it is
	 * @return the buttons that make sense now
	 */
	@NotNull List<Button> of(@NotNull String network, @NotNull AccountState account, long reader) {
		List<AccountVerb> verbs = Arrays.stream(AccountVerb.values()).filter(verb -> verb.getOffered().test(account)).toList();

		return of(network, account.account(), verbs, reader);
	}

	/**
	 * @param network the account's network
	 * @param account the account
	 * @param verbs   what the buttons do
	 * @param reader  whose it is
	 * @return a button for each
	 */
	public @NotNull List<Button> of(@NotNull String network, @NotNull Account account, @NotNull List<AccountVerb> verbs, long reader) {
		return verbs.stream()
				.map(verb -> interactions.createKeyedButton(verb.getStyle(), AccountVerb.PATH,
						new AccountKey(verb, network, account.getId()).write(), texts.resolve(verb.getLabel(), reader)))
				.toList();
	}
}
