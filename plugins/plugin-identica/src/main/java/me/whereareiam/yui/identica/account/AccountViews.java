package me.whereareiam.yui.identica.account;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.identica.connection.network.Networks;
import me.whereareiam.yui.identica.look.AccountLook;
import me.whereareiam.yui.identica.network.NetworkChoice;
import me.whereareiam.yui.identica.network.NetworkInput;
import me.whereareiam.yui.identica.protocol.BotAction;
import me.whereareiam.yui.identica.protocol.BotRequest;
import me.whereareiam.yui.identica.protocol.ResultStatus;
import me.whereareiam.yui.identica.protocol.model.AccountState;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Shows a member their accounts of a network, in a reply only they see: the one they have, a menu of several, or how to
 * link the first. Who is linked is asked of the network each time.
 */
@Component
@RequiredArgsConstructor
public class AccountViews {
	private final @NotNull Networks networks;
	private final @NotNull NetworkChoice choice;
	private final @NotNull AccountLook look;
	private final @NotNull Outcomes outcomes;
	private final @NotNull InteractionService interactions;

	@Action("account")
	public void open(@NotNull ActionContext context, @NotNull NetworkInput input) {
		String network = choice.of(input);
		IReplyCallback interaction = context.getInteraction();
		interaction.deferReply(true).queue();

		show(interaction, network, null);
	}

	@ComponentListener(AccountLook.PICK)
	public void onPick(@NotNull StringSelectInteractionEvent event) {
		String network = interactions.getKey(event);
		event.deferEdit().queue();
		if (network == null || event.getValues().isEmpty()) return;

		if (choice.has(network)) show(event, network, event.getValues().getFirst());
		else outcomes.tell(event, network, ResultStatus.OFFLINE);
	}

	/**
	 * Shows the member's account in the interaction's message, as it stands now.
	 *
	 * @param interaction what the member did, deferred already
	 * @param network     the network
	 * @param account     the account's id, or null for the one they have; one that is no longer theirs shows the others
	 */
	public void show(@NotNull IReplyCallback interaction, @NotNull String network, @Nullable String account) {
		long member = interaction.getUser().getIdLong();
		networks.ask(network, BotRequest.of(BotAction.ACCOUNT_SHOW, member)).thenAccept(result -> {
			if (result.getStatus() != ResultStatus.OK) {
				outcomes.tell(interaction, network, result.getStatus());
				return;
			}

			MessageCreateData view = view(network, result.getAccounts(), account, member);
			interaction.getHook().editOriginal(MessageEditData.fromCreateData(view)).queue();
		});
	}

	private MessageCreateData view(String network, List<AccountState> accounts, @Nullable String account, long member) {
		if (accounts.isEmpty()) return look.none(network, member);
		if (accounts.size() == 1) return look.account(network, accounts.getFirst(), member);

		return accounts.stream()
				.filter(one -> one.getId().equals(account))
				.findFirst()
				.map(one -> look.account(network, one, member))
				.orElseGet(() -> look.pick(network, accounts, member));
	}
}
