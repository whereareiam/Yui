package me.whereareiam.yui.common.panel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.panel.PanelDrawing;
import me.whereareiam.yui.common.panel.draw.PanelRenderer;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The panels shown in replies only one member sees, kept in memory with their controls' bindings for as long as Discord
 * shows such a reply. Their controls carry the reply's key before their place, so a click finds them without a message.
 */
@Component
@RequiredArgsConstructor
class PanelViews {
	/**
	 * How long Discord shows a reply only one member sees.
	 */
	private static final Duration SHOWN = Duration.ofMinutes(15);

	private final Map<String, Shown> views = new ConcurrentHashMap<>();

	private final @NotNull PanelRenderer renderer;
	private final @NotNull Clock clock;

	/**
	 * Answers the interaction with the panel, once its controls were checked.
	 *
	 * @param interaction the interaction, not answered yet
	 * @param member      who sees it
	 * @param view        the panel with its controls bound
	 * @throws IllegalArgumentException when the panel shows nothing, or more embeds than a message holds
	 */
	void show(@NotNull IReplyCallback interaction, @NotNull Fluctlight member, @NotNull KeptPanel view) {
		forgetOld();

		List<MessageEmbed> shown = renderer.embeds(view.getPanel(), member);
		if (shown.isEmpty() || shown.size() > PanelDrawing.MAX_EMBEDS) {
			view.close();
			throw new IllegalArgumentException("The reply panel " + view.getPanel().getId() + " shows " + shown.size()
					+ " embeds; a reply shows 1 to " + PanelDrawing.MAX_EMBEDS);
		}

		String key = UUID.randomUUID().toString();
		views.put(key, new Shown(view, clock.instant()));
		view.checked().thenRun(() -> interaction.reply(renderer.view(view, shown, key, member)).setEphemeral(true).queue());
	}

	/**
	 * @param key a used control's key: the reply's key, {@value PanelRenderer#VIEW} and its place
	 * @return its binding, while the reply is shown
	 */
	@NotNull Optional<ActionBinding> control(@NotNull String key) {
		int separator = key.lastIndexOf(PanelRenderer.VIEW);
		if (separator < 0) return Optional.empty();

		Shown view = views.get(key.substring(0, separator));

		return view == null ? Optional.empty() : view.panel().control(key.substring(separator + 1));
	}

	private void forgetOld() {
		Instant oldest = clock.instant().minus(SHOWN);
		views.values().removeIf(view -> {
			boolean old = view.since().isBefore(oldest);
			if (old) view.panel().close();

			return old;
		});
	}

	/**
	 * A panel shown in a reply, and since when.
	 */
	private record Shown(KeptPanel panel, Instant since) {
	}
}
