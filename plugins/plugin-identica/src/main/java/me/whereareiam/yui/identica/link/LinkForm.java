package me.whereareiam.yui.identica.link;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.identica.account.Outcomes;
import me.whereareiam.yui.identica.connection.network.Networks;
import me.whereareiam.yui.identica.look.AccountLook;
import me.whereareiam.yui.identica.message.GeneratedLinkMessages;
import me.whereareiam.yui.identica.message.GeneratedNetworkMessages;
import me.whereareiam.yui.identica.message.LinkMessages;
import me.whereareiam.yui.identica.network.NetworkChoice;
import me.whereareiam.yui.identica.network.NetworkInput;
import me.whereareiam.yui.identica.protocol.BotAction;
import me.whereareiam.yui.identica.protocol.BotRequest;
import me.whereareiam.yui.identica.protocol.ResultStatus;
import me.whereareiam.yui.identica.protocol.model.Account;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.callbacks.IModalCallback;
import net.dv8tion.jda.api.interactions.modals.ModalMapping;
import net.dv8tion.jda.api.modals.Modal;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * Asks a member for the code they got in the game and hands it to the network, which asks the player there whether the
 * Discord account is theirs.
 */
@Component
@RequiredArgsConstructor
public class LinkForm extends ListenerAdapter {
	private static final LinkMessages MESSAGES = new GeneratedLinkMessages();
	private static final String FORM = "identica-link:";
	private static final String CODE = "code";
	private static final int LONGEST_CODE = 32;

	private final @NotNull Networks networks;
	private final @NotNull NetworkChoice choice;
	private final @NotNull WaitingLinks waiting;
	private final @NotNull Outcomes outcomes;
	private final @NotNull Replies replies;
	private final @NotNull TextService texts;
	private final @NotNull InteractionService interactions;

	@Action("link")
	public void open(@NotNull ActionContext context, @NotNull NetworkInput input) {
		String network = choice.of(input);
		if (context.getInteraction() instanceof IModalCallback interaction)
			interaction.replyModal(form(network, context.getMember().getId())).queue();
	}

	@ComponentListener(AccountLook.ENTER)
	public void onEnter(@NotNull ButtonInteractionEvent event) {
		ask(event, interactions.getKey(event));
	}

	/**
	 * Asks for the code, from a button that carries the network.
	 *
	 * @param event   the click
	 * @param network the network, or null when the button lost it
	 */
	public void ask(@NotNull ButtonInteractionEvent event, @Nullable String network) {
		if (network != null && choice.has(network)) event.replyModal(form(network, event.getUser().getIdLong())).queue();
		else replies.warning(event, new GeneratedNetworkMessages().problem().unknown());
	}

	@Override
	public void onModalInteraction(@NotNull ModalInteractionEvent event) {
		if (!event.getModalId().startsWith(FORM)) return;

		String network = event.getModalId().substring(FORM.length());
		ModalMapping code = event.getValue(CODE);
		event.deferReply(true).queue();
		if (code == null || !choice.has(network)) {
			replies.warning(event, new GeneratedNetworkMessages().problem().unknown());
			return;
		}

		redeem(event, network, code.getAsString().strip());
	}

	private void redeem(ModalInteractionEvent event, String network, String code) {
		long member = event.getUser().getIdLong();
		// The player may confirm before this answer is read, so the reply waits from the start.
		waiting.add(network, member, event.getHook());

		BotRequest request = BotRequest.of(BotAction.LINK_REDEEM, member).with("userName", event.getUser().getName()).with("code", code);
		networks.ask(network, request).thenAccept(result -> {
			Account account = result.getAccount();
			if (result.getStatus() == ResultStatus.ASK_IN_GAME && account != null) {
				waiting.asked(network, member, account.getName());
				return;
			}

			waiting.remove(network, member);
			outcomes.tell(event, network, result.getStatus());
		});
	}

	private Modal form(String network, long reader) {
		TextInput code = TextInput.create(CODE, TextInputStyle.SHORT).setRequired(true).setMaxLength(LONGEST_CODE).build();

		return Modal.create(FORM + network, texts.resolve(MESSAGES.form().title(), reader))
				.addComponents(Label.of(texts.resolve(MESSAGES.form().code(), reader), code))
				.build();
	}
}
