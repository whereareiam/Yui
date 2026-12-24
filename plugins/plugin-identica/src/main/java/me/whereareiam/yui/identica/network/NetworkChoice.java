package me.whereareiam.yui.identica.network;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.identica.config.IdenticaSettings;
import me.whereareiam.yui.identica.message.GeneratedNetworkMessages;
import me.whereareiam.yui.identica.message.NetworkMessages;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tells which network a button is about.
 */
@Component
@RequiredArgsConstructor
public class NetworkChoice {
	private static final NetworkMessages.Problem MESSAGES = new GeneratedNetworkMessages().problem();

	private final @NotNull ObjectProvider<IdenticaSettings> settings;
	private final @NotNull NetworkNames names;

	/**
	 * @param input what a button of a panel says
	 * @return the network's id
	 * @throws ActionRefusedException when there is no such network, or the button names none of several
	 */
	public @NotNull String of(@NotNull NetworkInput input) {
		Set<String> networks = settings.getObject().getNetworks().keySet();
		String named = input.getNetwork();
		if (named != null && networks.contains(named)) return named;
		if (named != null || networks.isEmpty()) throw new ActionRefusedException(MESSAGES.unknown());
		if (networks.size() > 1) {
			String called = networks.stream().map(names::of).collect(Collectors.joining(", "));
			throw new ActionRefusedException(MESSAGES.whichOne(called));
		}

		return networks.iterator().next();
	}

	/**
	 * @param network a network's id, as a button of an older message has it
	 * @return whether the server still has it
	 */
	public boolean has(@NotNull String network) {
		return settings.getObject().network(network).isPresent();
	}
}
