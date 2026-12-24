package me.whereareiam.yui.identica.link;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.identica.config.IdenticaSettings;
import me.whereareiam.yui.identica.connection.model.NetworkEvent;
import me.whereareiam.yui.identica.connection.network.Networks;
import me.whereareiam.yui.identica.protocol.BotAction;
import me.whereareiam.yui.identica.protocol.BotRequest;
import me.whereareiam.yui.identica.protocol.ResultStatus;
import me.whereareiam.yui.identica.protocol.model.Link;
import me.whereareiam.yui.identica.protocol.model.NetworkMessage;
import me.whereareiam.yui.links.api.LinkService;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tells Links who is linked: asks each network for all its links once it connects and every day, and
 * passes on each change it tells in between.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LinkSync {
	private static final int PAGE = 500;
	private static final Duration PERIOD = Duration.ofDays(1);
	private static final Duration AGAIN = Duration.ofMinutes(1);

	private final @NotNull Networks networks;
	private final @NotNull LinkService service;
	private final @NotNull ObjectProvider<IdenticaSettings> settings;
	private final @NotNull Scheduler scheduler;
	private final @NotNull Map<String, Listing> running = new ConcurrentHashMap<>();

	/**
	 * Starts asking every day.
	 */
	public void start() {
		scheduler.every("identica-links", PERIOD, () -> settings.getObject().getNetworks().keySet().forEach(this::list));
	}

	@EventListener
	public void onConnected(@NotNull NetworkEvent.Connected connected) {
		list(connected.network());
	}

	@EventListener
	public void onTold(@NotNull NetworkEvent.Told told) {
		String network = told.network();
		switch (told.message()) {
			case NetworkMessage.LinkCreated link -> {
				outdate(network);
				service.linked(NetworkAccounts.target(network), link.user(), link.account().getId());
			}
			case NetworkMessage.LinkRemoved link -> {
				outdate(network);
				service.unlinked(NetworkAccounts.target(network), link.user(), link.account().getId());
			}
			default -> {
			}
		}
	}

	private void list(String network) {
		Listing listing = new Listing();
		if (running.putIfAbsent(network, listing) == null) page(network, listing, "");
	}

	private void page(String network, Listing listing, String after) {
		BotRequest request = BotRequest.of(BotAction.LINKS_LIST).with("after", after).with("limit", PAGE);
		networks.ask(network, request).thenAccept(result -> {
			if (result.getStatus() != ResultStatus.OK) {
				running.remove(network);
				failed(network, result.getStatus());
				return;
			}

			listing.links.addAll(result.getLinks());
			String next = result.getNext();
			if (next != null && !next.equals(after)) page(network, listing, next);
			else finish(network, listing);
		});
	}

	// What changed while the pages came may be missing in them, so they are asked for again.
	private void finish(String network, Listing listing) {
		running.remove(network);
		if (listing.outdated) {
			list(network);
			return;
		}

		Map<Long, Set<String>> accounts = new HashMap<>();
		listing.links.forEach(link -> accounts.computeIfAbsent(link.getUser(), user -> new HashSet<>()).add(link.getAccount().getId()));
		service.replace(NetworkAccounts.target(network), accounts);
	}

	private void failed(String network, ResultStatus status) {
		// The next instance that connects sets it off again.
		if (status == ResultStatus.OFFLINE) return;

		log.warn("[Identica] Could not read the links of {}: {}", network, status);
		scheduler.after("identica-links-again", AGAIN, () -> list(network));
	}

	private void outdate(String network) {
		Listing listing = running.get(network);
		if (listing != null) listing.outdated = true;
	}

	/**
	 * The pages of a network's links read so far.
	 */
	private static final class Listing {
		private final List<Link> links = new ArrayList<>();
		private volatile boolean outdated;
	}
}
