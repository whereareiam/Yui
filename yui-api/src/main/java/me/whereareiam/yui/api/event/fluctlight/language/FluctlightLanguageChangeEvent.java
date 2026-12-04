package me.whereareiam.yui.api.event.fluctlight.language;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import me.whereareiam.yui.api.event.Cancellable;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

/**
 * Published before a user's primary language changes.
 * <p>
 * Published inside the change's transaction, before anything is saved. Listeners may only veto by cancelling it;
 * side effects belong to the event published after the change.
 */
@Getter
@RequiredArgsConstructor
public class FluctlightLanguageChangeEvent implements Cancellable {
	/**
	 * The user before the change.
	 */
	private final @NotNull Fluctlight fluctlight;

	/**
	 * The new primary language.
	 */
	private final @NotNull DiscordLocale language;

	@Setter
	private boolean cancelled;
}
