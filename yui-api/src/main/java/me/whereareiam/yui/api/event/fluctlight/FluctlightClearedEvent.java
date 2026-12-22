package me.whereareiam.yui.api.event.fluctlight;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.Fluctlight;
import org.jetbrains.annotations.NotNull;

/**
 * Published after a server was asked to forget a user, so that whoever keeps something about them there forgets it. The
 * languages the user speaks stay, as they are the same in every server.
 * <p>
 * Listen with {@link org.springframework.transaction.event.TransactionalEventListener} to receive it once the change
 * is committed. A failing listener is logged and does not undo the change.
 */
@Getter
@RequiredArgsConstructor
public class FluctlightClearedEvent {
	/**
	 * The user.
	 */
	private final @NotNull Fluctlight fluctlight;
}
