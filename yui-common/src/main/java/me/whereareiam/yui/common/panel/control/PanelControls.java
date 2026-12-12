package me.whereareiam.yui.common.panel.control;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.common.action.ActionMessages;
import me.whereareiam.yui.common.action.GeneratedActionMessages;
import me.whereareiam.yui.common.panel.DefaultPanelService;
import me.whereareiam.yui.common.panel.draw.PanelRenderer;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.EntitySelectInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * The controls of a panel, which find the panel by the message they are under, or by the reply they are in, and
 * themselves by their key, so they work on a panel posted before a restart: a button or a menu runs its action, which
 * may answer with a form; the form's values run the same control's action again. A control of a panel no longer kept
 * or shown, or one the panel no longer has, says it is not available, in a reply only the member sees.
 */
@Component
@RequiredArgsConstructor
public class PanelControls extends ListenerAdapter {
	private static final ActionMessages MESSAGES = new GeneratedActionMessages();

	private final @NotNull DefaultPanelService panels;
	private final @NotNull InteractionService interactions;
	private final @NotNull FluctlightService fluctlights;
	private final @NotNull Replies replies;

	@ComponentListener(PanelRenderer.BUTTON)
	public void onButton(@NotNull Fluctlight member, @NotNull ButtonInteractionEvent event) {
		run(member, event);
	}

	@ComponentListener(PanelRenderer.MENU)
	public void onMenu(@NotNull Fluctlight member, @NotNull StringSelectInteractionEvent event) {
		run(member, event);
	}

	@ComponentListener(PanelRenderer.PICKER)
	public void onPicker(@NotNull Fluctlight member, @NotNull EntitySelectInteractionEvent event) {
		run(member, event);
	}

	@Override
	public void onModalInteraction(@NotNull ModalInteractionEvent event) {
		PanelRenderer.formKey(event.getModalId()).ifPresent(key -> {
			Optional<Fluctlight> member = fluctlights.get(event.getUser().getIdLong());
			long message = event.getMessage() == null ? 0 : event.getMessage().getIdLong();
			Optional<ActionBinding> control = panels.control(message, key);
			if (member.isPresent() && control.isPresent()) {
				control.get().run(ActionContext.of(member.get(), event));
				return;
			}

			replies.warning(event, MESSAGES.problem().unavailable());
		});
	}

	private void run(Fluctlight member, GenericComponentInteractionCreateEvent event) {
		String key = interactions.getKey(event);
		Optional<ActionBinding> control = panels.control(event.getMessageIdLong(), key);
		if (control.isPresent() && key != null) control.get().run(ActionContext.of(member, event, PanelRenderer.form(key)));
		else replies.warning(event, MESSAGES.problem().unavailable());
	}
}
