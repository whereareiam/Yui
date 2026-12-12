package me.whereareiam.yui.api.panel;

/**
 * What a panel shows: fixed texts, {@link PanelTexts}, which Yui draws in the server's language, or embeds its owner
 * draws each time Yui draws the panel, {@link PanelDrawing}.
 *
 * <pre>{@code
 * PanelContent rules = PanelTexts.builder().title(MESSAGES.rules().title()).build();
 * PanelContent room = (PanelDrawing) () -> List.of(settings(room));
 * }</pre>
 */
public sealed interface PanelContent permits PanelTexts, PanelDrawing {
}
