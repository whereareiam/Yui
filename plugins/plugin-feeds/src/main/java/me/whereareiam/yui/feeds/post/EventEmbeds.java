package me.whereareiam.yui.feeds.post;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.config.style.embed.Embed;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.model.EventFilter;
import me.whereareiam.yui.feeds.model.RouteEvents;
import me.whereareiam.yui.feeds.model.RouteSettings;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * An event's embed as its route posts it: the route's own for the event, or else Feeds' own of its kind and action
 * ({@code feeds:issue.closed}) when there is one, or of its kind ({@code feeds:issue}), filled in with the event's
 * {@link EventValues values}. An embed that comes out empty is logged, and nothing is posted.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EventEmbeds {
	private static final String OWN = "feeds:";

	private final @NotNull Embeds embeds;

	/**
	 * @param route the route that posts it
	 * @param event the event
	 * @return its embed; empty when it comes out empty
	 */
	public @NotNull Optional<MessageEmbed> render(@NotNull RouteSettings route, @NotNull FeedEvent event) {
		Embed embed = route.getEvents().embed(event).orElseGet(() -> Embed.of(own(event.getKind(), event.getAction())));
		EmbedBuilder filled = embeds.of(embed, EventValues.of(event));
		if (!filled.isEmpty()) return Optional.of(filled.build());

		log.warn("[Feeds] The embed of a {} event comes out empty, so nothing is posted", event.getKind().getKey());

		return Optional.empty();
	}

	/**
	 * @param route a route that posts embeds
	 * @return what is wrong with the embeds it posts the events it takes with, each with the event; empty when nothing is
	 */
	public @NotNull List<String> faults(@NotNull RouteSettings route) {
		Set<String> faults = new LinkedHashSet<>();
		for (RouteEvents.Entry entry : route.getEvents().all()) {
			for (EventAction action : actions(entry.filter())) {
				Embed embed = entry.embed() != null ? entry.embed() : Embed.of(own(entry.filter().getKind(), action));
				embeds.faults(embed, EventValues::gives).forEach(fault -> faults.add(entry.filter() + ": " + fault));
			}
		}

		return List.copyOf(faults);
	}

	// Feeds' own embed of a kind and action, or of the kind when it has none for the action.
	private String own(EventKind kind, @Nullable EventAction action) {
		String name = OWN + kind.getKey();
		if (action == null) return name;

		String specific = name + "." + action.getKey();

		return embeds.has(specific) ? specific : name;
	}

	// The actions an entry takes: its own, or each of its kind's; a kind without actions takes events without one.
	private static List<@Nullable EventAction> actions(EventFilter filter) {
		if (filter.getAction() != null) return List.of(filter.getAction());

		List<@Nullable EventAction> actions = new ArrayList<>(filter.getKind().getActions());
		if (actions.isEmpty()) actions.add(null);

		return actions;
	}
}
