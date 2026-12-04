package me.whereareiam.yui.api.event.fluctlight.language;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

/**
 * Published after a user's primary language changed.
 * <p>
 * Listen with {@link org.springframework.transaction.event.TransactionalEventListener} to receive it once the change
 * is committed. A failing listener is logged and does not undo the change.
 */
@Getter
@RequiredArgsConstructor
public class FluctlightLanguageChangedEvent {
	/**
	 * The user after the change.
	 */
	private final @NotNull Fluctlight fluctlight;

	/**
	 * The primary language before the change.
	 */
	private final @NotNull DiscordLocale previousLanguage;
}
