package me.whereareiam.yui.identica.account;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.message.DirectNotes;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.identica.connection.network.Networks;
import me.whereareiam.yui.identica.look.AccountKey;
import me.whereareiam.yui.identica.look.AccountLook;
import me.whereareiam.yui.identica.look.AccountVerb;
import me.whereareiam.yui.identica.message.AccountMessages;
import me.whereareiam.yui.identica.message.GeneratedAccountMessages;
import me.whereareiam.yui.identica.message.GeneratedNetworkMessages;
import me.whereareiam.yui.identica.network.NetworkChoice;
import me.whereareiam.yui.identica.protocol.BotAction;
import me.whereareiam.yui.identica.protocol.BotRequest;
import me.whereareiam.yui.identica.protocol.ResultStatus;
import me.whereareiam.yui.identica.protocol.model.Account;
import me.whereareiam.yui.identica.protocol.model.AccountState;
import me.whereareiam.yui.identica.protocol.model.Result;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Does what a button of an account says, in the member's own view of it and in the direct messages about its logins.
 * The network decides whether the account is the member's.
 */
@Component
@RequiredArgsConstructor
public class AccountControls {
	private static final AccountMessages MESSAGES = new GeneratedAccountMessages();

	private final @NotNull Networks networks;
	private final @NotNull NetworkChoice choice;
	private final @NotNull AccountViews views;
	private final @NotNull AccountLook look;
	private final @NotNull DirectNotes notes;
	private final @NotNull Outcomes outcomes;
	private final @NotNull Replies replies;
	private final @NotNull InteractionService interactions;

	@ComponentListener(AccountVerb.PATH)
	public void onButton(@NotNull ButtonInteractionEvent event) {
		AccountKey key = AccountKey.read(interactions.getKey(event)).filter(read -> choice.has(read.getNetwork())).orElse(null);
		if (key == null) {
			replies.warning(event, new GeneratedNetworkMessages().problem().unknown());
			return;
		}

		event.deferEdit().queue();
		switch (key.getVerb()) {
			case KICK -> ask(event, key, BotAction.ACCOUNT_KICK).thenAccept(status -> kicked(event, key, status));
			case CONFIRM_ON -> confirm(event, key);
			case CONFIRM_OFF -> set(event, key, BotAction.CONFIRMATION_SET, false);
			case NOTICES_ON -> set(event, key, BotAction.NOTICES_SET, true);
			case NOTICES_OFF -> set(event, key, BotAction.NOTICES_SET, false);
			case RESET -> reset(event, key);
			case BLOCK, BLOCK_ACCOUNT, NOT_ME ->
					ask(event, key, BotAction.ACCOUNT_BLOCK).thenAccept(status -> guarded(event, key, status, true));
			case UNBLOCK -> ask(event, key, BotAction.ACCOUNT_UNBLOCK).thenAccept(status -> guarded(event, key, status, false));
			case UNLINK -> ask(event, key, BotAction.ACCOUNT_UNLINK).thenAccept(status -> done(event, key, status));
		}
	}

	private CompletableFuture<ResultStatus> ask(ButtonInteractionEvent event, AccountKey key, BotAction action) {
		return networks.ask(key.getNetwork(), request(event, key, action)).thenApply(Result::getStatus);
	}

	private void set(ButtonInteractionEvent event, AccountKey key, BotAction action, boolean on) {
		networks.ask(key.getNetwork(), request(event, key, action).with("on", on)).thenAccept(result -> {
			// Turning confirmation on or off is finished in the game, by the player of this account.
			if (result.getStatus() == ResultStatus.NOT_ONLINE) replies.warning(event, MESSAGES.problem().joinFirst());
			else done(event, key, result.getStatus());
		});
	}

	// A member whom no direct message reaches could never answer, and so never log in.
	private void confirm(ButtonInteractionEvent event, AccountKey key) {
		long member = event.getUser().getIdLong();
		notes.send(member, look.introduction(member)).whenComplete((sent, unreachable) -> {
			if (unreachable != null) replies.warning(event, MESSAGES.problem().unreachable());
			else set(event, key, BotAction.CONFIRMATION_SET, true);
		});
	}

	private void reset(ButtonInteractionEvent event, AccountKey key) {
		networks.ask(key.getNetwork(), request(event, key, BotAction.PASSWORD_RESET)).thenAccept(result -> {
			if (result.getStatus() != ResultStatus.OK) {
				outcomes.tell(event, key.getNetwork(), result.getStatus());
				return;
			}

			long member = event.getUser().getIdLong();
			account(event, key).thenAccept(account -> replies.show(event, look.password(account.getName(), result, member)));
		});
	}

	private void guarded(ButtonInteractionEvent event, AccountKey key, ResultStatus status, boolean blocked) {
		if (status != ResultStatus.OK || event.isFromGuild()) {
			done(event, key, status);
			return;
		}

		long member = event.getUser().getIdLong();
		account(event, key).thenAccept(account -> event.getHook()
				.editOriginal(MessageEditData.fromCreateData(look.protection(key.getNetwork(), account, blocked, member)))
				.queue());
	}

	// A button carries the account's id alone, and its name is Identica's to say.
	private CompletableFuture<Account> account(ButtonInteractionEvent event, AccountKey key) {
		BotRequest request = BotRequest.of(BotAction.ACCOUNT_SHOW, event.getUser().getIdLong());

		return networks.ask(key.getNetwork(), request).thenApply(result -> result.getAccounts().stream()
				.filter(account -> account.getId().equals(key.getAccount()))
				.map(AccountState::account)
				.findFirst()
				.orElseGet(() -> new Account(key.getAccount(), key.getAccount())));
	}

	private void kicked(ButtonInteractionEvent event, AccountKey key, ResultStatus status) {
		if (status == ResultStatus.OK) replies.success(event, MESSAGES.result().kicked());
		done(event, key, status);
	}

	private void done(ButtonInteractionEvent event, AccountKey key, ResultStatus status) {
		if (status != ResultStatus.OK) outcomes.tell(event, key.getNetwork(), status);
		boolean changed = status == ResultStatus.OK || status == ResultStatus.NOT_LINKED || status == ResultStatus.NOT_ONLINE;
		if (changed && event.isFromGuild()) views.show(event, key.getNetwork(), key.getAccount());
	}

	private static BotRequest request(ButtonInteractionEvent event, AccountKey key, BotAction action) {
		return BotRequest.of(action, event.getUser().getIdLong()).with("account", key.getAccount());
	}
}
