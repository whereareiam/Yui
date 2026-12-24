package me.whereareiam.yui.identica.link;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelService;
import me.whereareiam.yui.api.panel.PanelTexts;
import me.whereareiam.yui.api.panel.type.PanelButtonStyle;
import me.whereareiam.yui.identica.IdenticaPlugin;
import me.whereareiam.yui.identica.config.IdenticaSettings;
import me.whereareiam.yui.identica.message.GeneratedLinkMessages;
import me.whereareiam.yui.identica.message.LinkMessages;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Keeps the message that tells how to link in each network's channel, with a button for the code and one for the
 * member's account. Its texts are {@code link.invitation} of {@code messages/<locale>.yml}.
 */
@Component
@RequiredArgsConstructor
public class NetworkPanels {
	private static final LinkMessages.Invitation INVITATION = new GeneratedLinkMessages().invitation();
	private static final String NETWORK = "network";

	private final @NotNull PanelService panels;
	private final @NotNull ObjectProvider<IdenticaSettings> settings;
	private final @NotNull Atlas atlas;

	/**
	 * Keeps a panel for each network with a channel, and drops that of one without.
	 */
	public void keep() {
		settings.getObject().getNetworks().forEach((name, network) -> {
			ChannelRef channel = network.getChannel();
			if (channel == null) panels.drop(id(name));
			else panels.keep(panel(name, atlas.id(channel)));
		});
	}

	private static Panel panel(String network, long channel) {
		return Panel.builder()
				.id(id(network))
				.channel(channel)
				.content(PanelTexts.builder().title(INVITATION.title()).description(INVITATION.description()).build())
				.control(button("link", network, PanelButtonStyle.PRIMARY))
				.control(button("account", network, PanelButtonStyle.SECONDARY))
				.build();
	}

	private static ActionButton button(String action, String network, PanelButtonStyle style) {
		return ActionButton.builder().action(IdenticaPlugin.ID + ":" + action).with(NETWORK, network).style(style).build();
	}

	private static String id(String network) {
		return "network-" + network;
	}
}
