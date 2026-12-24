package me.whereareiam.yui.identica.link;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.identica.IdenticaPlugin;
import me.whereareiam.yui.identica.config.IdenticaSettings;
import me.whereareiam.yui.identica.connection.network.Networks;
import me.whereareiam.yui.identica.message.GeneratedActionMessages;
import me.whereareiam.yui.identica.message.GeneratedLinkMessages;
import me.whereareiam.yui.identica.message.LinkMessages;
import me.whereareiam.yui.identica.protocol.BotAction;
import me.whereareiam.yui.identica.protocol.BotRequest;
import me.whereareiam.yui.links.api.LinkSource;
import me.whereareiam.yui.links.api.model.LinkInvitation;
import me.whereareiam.yui.links.api.model.LinkTarget;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * What Identica lets members link: an account of each network, with a code from the game.
 */
@Component
@RequiredArgsConstructor
public class NetworkAccounts implements LinkSource {
	private static final LinkMessages.Invitation INVITATION = new GeneratedLinkMessages().invitation();

	private final @NotNull ObjectProvider<IdenticaSettings> settings;
	private final @NotNull Networks networks;
	private final @NotNull LinkForm form;
	private final @NotNull TextService texts;

	/**
	 * @param network a network's id
	 * @return the network as Links knows it
	 */
	public static @NotNull LinkTarget target(@NotNull String network) {
		return LinkTarget.of(IdenticaPlugin.ID, network);
	}

	@Override
	public @NotNull List<String> names() {
		return List.copyOf(settings.getObject().getNetworks().keySet());
	}

	@Override
	public @NotNull LinkInvitation invitation(@NotNull String name, long reader) {
		return new LinkInvitation(
				texts.resolve(INVITATION.title(), reader),
				texts.resolve(INVITATION.description(), reader),
				texts.resolve(new GeneratedActionMessages().link().label(), reader),
				null
		);
	}

	@Override
	public void begin(@NotNull String name, @NotNull ButtonInteractionEvent click) {
		form.ask(click, name);
	}

	@Override
	public @NotNull CompletableFuture<Boolean> isLinked(@NotNull String name, long member) {
		return networks.ask(name, BotRequest.of(BotAction.ACCOUNT_SHOW, member)).thenApply(result -> !result.getAccounts().isEmpty());
	}
}
