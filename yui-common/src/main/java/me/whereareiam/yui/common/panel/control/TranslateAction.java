package me.whereareiam.yui.common.panel.control;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.panel.PanelTexts;
import me.whereareiam.yui.common.action.ActionMessages;
import me.whereareiam.yui.common.action.GeneratedActionMessages;
import me.whereareiam.yui.common.panel.DefaultPanelService;
import me.whereareiam.yui.common.panel.KeptPanel;
import me.whereareiam.yui.common.panel.draw.PanelRenderer;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Yui's own action {@code translate}, Read in my language: finds the panel by the message it was set off from and shows
 * its texts to the member in their language, in a reply only they see. It works on panels of fixed texts; a panel its
 * owner draws, or one no longer kept, is refused as not available.
 */
@Component
@RequiredArgsConstructor
public class TranslateAction {
	private static final ActionMessages MESSAGES = new GeneratedActionMessages();

	private final @NotNull DefaultPanelService panels;
	private final @NotNull PanelRenderer renderer;
	private final @NotNull Replies replies;

	@Action(DefaultPanelService.TRANSLATE)
	public void translate(@NotNull ActionContext context) {
		Message message = context.getMessage();
		Optional<PanelTexts> texts = Optional.ofNullable(message)
				.flatMap(shown -> panels.byMessage(shown.getIdLong()))
				.flatMap(KeptPanel::texts);
		PanelTexts shown = texts.orElseThrow(() -> new ActionRefusedException(MESSAGES.problem().unavailable()));

		replies.show(context.getInteraction(), renderer.embed(shown, context.getMember()));
	}
}
