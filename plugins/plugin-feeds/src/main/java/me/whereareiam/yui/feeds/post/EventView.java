package me.whereareiam.yui.feeds.post;

import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.post.presentation.ActivityPresentation;
import me.whereareiam.yui.feeds.post.presentation.EventPresentation;
import me.whereareiam.yui.feeds.post.presentation.ProjectPresentation;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Chooses the source's presentation once for the whole embed.
 */
@Component
public class EventView {
	private final ProjectPresentation project;
	private final ActivityPresentation activity;

	public EventView(@NotNull TextService texts, @NotNull PostEmbeds embeds) {
		project = new ProjectPresentation(texts, embeds);
		activity = new ActivityPresentation(texts, embeds);
	}

	public @NotNull MessageEmbed render(@NotNull FeedEvent event) {
		EventPresentation presentation = switch (event.getSource().getHeading()) {
			case PROJECT -> project;
			case SENDER -> activity;
		};

		return presentation.render(event, EventTitles.of(event));
	}
}
