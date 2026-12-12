package me.whereareiam.yui.adapter.command.executor.plugin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.executor.plugin.view.PluginCategoryView;
import me.whereareiam.yui.adapter.command.executor.plugin.view.PluginOverview;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.CommandErrorMessages;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.GeneratedCommandErrorMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * {@code /plugin [action] [plugin]}: managing Yui's plugins from Discord. Without an action it shows the overview
 * ({@link PluginOverview}); with one, that {@link Category}'s view ({@link PluginCategoryView}); with a plugin too, it
 * applies the action to it ({@link PluginActions}). This class answers the command and every button of those screens
 * and hands each to the part that owns it; reloading every plugin is {@link PluginReloadAll}'s.
 */
@Component
@RequiredArgsConstructor
public class PluginCommand {
	private static final CommandErrorMessages ERRORS = new GeneratedCommandErrorMessages();

	private final @NotNull FluctlightService fluctlightService;
	private final @NotNull PluginOverview overview;
	private final @NotNull PluginCategoryView view;
	private final @NotNull PluginActions actions;
	private final @NotNull PluginReloadAll reloadAll;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;

	@Definition("plugin")
	@Command("plugin [action] [plugin]")
	public void onCommand(
			@NotNull Interaction interaction,
			@Argument("action") @Nullable Category action,
			@Argument("plugin") @Nullable String pluginArg
	) {
		Fluctlight fluctlight = interaction.getFluctlight();

		if (action == null) {
			interaction.getReplyCallback()
					.replyEmbeds(overview.embed(fluctlight).build())
					.setEphemeral(true)
					.addComponents(overview.controls(fluctlight))
					.queue();
			return;
		}

		if (pluginArg == null) {
			view.render(interaction.getReplyCallback(), fluctlight, action, false);
			return;
		}

		actions.applyAndReply(interaction.getReplyCallback(), fluctlight, action, pluginArg);
	}

	@ComponentListener(PluginListeners.CATEGORY)
	public void onCategory(@NotNull Fluctlight fluctlight, @NotNull ButtonInteractionEvent event) {
		String payload = interactions.getPayload(event);
		Category category = payload == null ? null : Category.of(payload);

		event.deferEdit().queue();
		if (category == null) {
			invalidButton(event, fluctlight);
			return;
		}

		view.render(event, fluctlight, category, true);
	}

	@ComponentListener(PluginListeners.SELECT)
	public void onSelect(@NotNull Fluctlight fluctlight, @NotNull ButtonInteractionEvent event) {
		String payload = interactions.getPayload(event);

		event.deferEdit().queue();
		if (payload == null || !payload.contains("|")) {
			invalidButton(event, fluctlight);
			return;
		}

		Category category = Category.of(payload.substring(0, payload.indexOf('|')));
		String pluginId = payload.substring(payload.indexOf('|') + 1);
		if (category == null) {
			actions.failed(event, fluctlight, pluginId);
			return;
		}

		actions.applyAndShow(event, fluctlight, category, pluginId);
	}

	@ComponentListener(PluginListeners.BACK)
	public void onBack(@NotNull ButtonInteractionEvent event) {
		event.deferEdit().queue();

		Optional<Fluctlight> fluctlightOpt = fluctlightService.get(event.getUser().getIdLong());
		if (fluctlightOpt.isEmpty()) return;

		Fluctlight fluctlight = fluctlightOpt.get();
		event.getHook()
				.editOriginalEmbeds(overview.embed(fluctlight).build())
				.setComponents(overview.controls(fluctlight))
				.queue();
	}

	@ComponentListener(PluginListeners.RELOAD_ALL)
	public void onReloadAll(@NotNull ButtonInteractionEvent event) {
		event.deferEdit().queue();
		fluctlightService.get(event.getUser().getIdLong()).ifPresent(fluctlight -> reloadAll.ask(event, fluctlight));
	}

	@ComponentListener(PluginListeners.RELOAD_ALL_CONFIRM)
	public void onReloadAllConfirm(@NotNull ButtonInteractionEvent event) {
		event.deferEdit().queue();
		fluctlightService.get(event.getUser().getIdLong()).ifPresent(fluctlight -> reloadAll.reload(event, fluctlight));
	}

	@ComponentListener(PluginListeners.RELOAD_ALL_CANCEL)
	public void onReloadAllCancel(@NotNull ButtonInteractionEvent event) {
		event.deferEdit().queue();

		long userId = event.getUser().getIdLong();
		reloadAll.cancel(event, fluctlightService.get(userId).map(Fluctlight::getId).orElse(userId));
	}

	private void invalidButton(ButtonInteractionEvent event, Fluctlight fluctlight) {
		event.getHook().editOriginalEmbeds(embeds.error()
						.setTitle(texts.resolve(ERRORS.validation().invalidButton(), fluctlight))
						.build())
				.setComponents()
				.queue();
	}
}
