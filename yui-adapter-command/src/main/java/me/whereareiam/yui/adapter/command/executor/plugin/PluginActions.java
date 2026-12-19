package me.whereareiam.yui.adapter.command.executor.plugin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.exception.ExtensionException;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.yui.adapter.command.executor.plugin.view.PluginCategoryView;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.PluginMessages;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.PluginManager;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Applies a {@link Category}'s action to one plugin, named in {@code /plugin <action> <plugin>} or by its button in
 * the view, and shows the view again, or what failed. Rescan applies to no single plugin and always fails here.
 */
@Component
@RequiredArgsConstructor
class PluginActions {
	private static final PluginMessages MESSAGES = new GeneratedCommandMessages().plugin();

	private final @NotNull PluginManager pluginManager;
	private final @NotNull PluginCategoryView view;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull Replies replies;

	/**
	 * Applies the action and answers the command with the view, or with what failed.
	 *
	 * @param reply      the command's interaction
	 * @param fluctlight the member
	 * @param category   the action's view
	 * @param pluginId   the plugin's id
	 */
	void applyAndReply(
			@NotNull IReplyCallback reply,
			@NotNull Fluctlight fluctlight,
			@NotNull Category category,
			@NotNull String pluginId
	) {
		if (apply(category, pluginId).isPresent()) {
			replies.error(reply, MESSAGES.action().errorTitle(pluginId));
			return;
		}

		view.render(reply, fluctlight, category, false);
	}

	/**
	 * Applies the action and shows the view again in the deferred button's message, or what failed.
	 *
	 * @param event      the plugin's button's interaction
	 * @param fluctlight the member
	 * @param category   the action's view
	 * @param pluginId   the plugin's id
	 */
	void applyAndShow(
			@NotNull ButtonInteractionEvent event,
			@NotNull Fluctlight fluctlight,
			@NotNull Category category,
			@NotNull String pluginId
	) {
		if (apply(category, pluginId).isPresent()) {
			failed(event, fluctlight, pluginId);
			return;
		}

		view.refresh(event, fluctlight, category);
	}

	/**
	 * Shows in the deferred button's message that the action on the plugin failed.
	 *
	 * @param event      the plugin's button's interaction
	 * @param fluctlight the member
	 * @param pluginId   the plugin's id, or what the button named instead
	 */
	void failed(@NotNull ButtonInteractionEvent event, @NotNull Fluctlight fluctlight, @NotNull String pluginId) {
		event.getHook().editOriginalEmbeds(error(fluctlight, pluginId).build()).setComponents().queue();
	}

	// What failed, or nothing when the action applied.
	private Optional<String> apply(Category category, String pluginId) {
		return switch (category) {
			case ENABLE -> attempt(() -> pluginManager.enable(pluginId));
			case DISABLE -> attempt(() -> pluginManager.disable(pluginId));
			case RELOAD -> attempt(() -> pluginManager.reload(pluginId));
			case RESCAN -> Optional.of("unsupported");
		};
	}

	private EmbedBuilder error(Fluctlight fluctlight, String pluginId) {
		return embeds.error().setTitle(texts.resolve(MESSAGES.action().errorTitle(pluginId), fluctlight));
	}

	private static Optional<String> attempt(Change change) {
		try {
			change.run();
			return Optional.empty();
		} catch (ExtensionException exception) {
			return Optional.of(String.valueOf(exception.getMessage()));
		}
	}

	@FunctionalInterface
	private interface Change {
		@NotNull InstalledExtension run() throws ExtensionException;
	}
}
