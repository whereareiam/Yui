package me.whereareiam.yui.adapter.command.executor.plugin.view;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.yui.adapter.command.executor.plugin.Category;
import me.whereareiam.yui.adapter.command.executor.plugin.PluginListeners;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.PluginMessages;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.PluginManager;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The view of one {@link Category} of {@code /plugin}: the plugins its action applies to, a numbered button for each
 * where the action applies to one, and the way back to {@link PluginOverview}. Opening the rescan view rescans.
 */
@Component
@RequiredArgsConstructor
public class PluginCategoryView {
	private static final PluginMessages MESSAGES = new GeneratedCommandMessages().plugin();
	private static final Words WORDS = new GeneratedWords();
	private static final int BUTTONS_PER_ROW = 5;

	private final @NotNull PluginManager pluginManager;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;
	private final @NotNull PluginLines lines;

	/**
	 * Shows the view: edits the message of a button, or answers the command with it.
	 *
	 * @param event      where the member asked
	 * @param fluctlight the member
	 * @param category   the view
	 * @param showBack   whether the view leads back to the overview
	 */
	public void render(@NotNull IReplyCallback event, @NotNull Fluctlight fluctlight, @NotNull Category category, boolean showBack) {
		EmbedBuilder embed = embed(category, fluctlight);
		List<Button> buttons = buttons(category);

		List<ActionRow> rows = toRows(buttons, showBack, fluctlight, category);
		if (event instanceof ButtonInteractionEvent btn) {
			btn.getHook().editOriginalEmbeds(embed.build())
					.setComponents(rows)
					.queue();
			return;
		}

		if (buttons.isEmpty()) {
			event.replyEmbeds(embed.build())
					.setEphemeral(true)
					.queue();
			return;
		}

		event.replyEmbeds(embed.build())
				.setEphemeral(true)
				.setComponents(rows)
				.queue();
	}

	/**
	 * Shows the view again in the message of a deferred button, after its action applied to a plugin.
	 *
	 * @param event      the button's interaction
	 * @param fluctlight the member
	 * @param category   the view
	 */
	public void refresh(@NotNull ButtonInteractionEvent event, @NotNull Fluctlight fluctlight, @NotNull Category category) {
		EmbedBuilder embed = embed(category, fluctlight);
		List<ActionRow> rows = toRows(buttons(category), true, fluctlight, category);

		event.getHook().editOriginalEmbeds(embed.build()).setComponents(rows).queue();
	}

	private EmbedBuilder embed(Category category, Fluctlight fluctlight) {
		if (category == Category.RESCAN) pluginManager.rescan();

		EmbedBuilder embed = embeds.secondary();
		embed.setTitle(texts.resolve(category.texts(MESSAGES).title(), fluctlight));

		String content = content(category, fluctlight);
		if (!content.isBlank()) embed.setDescription(content);

		return embed;
	}

	// The view's description, and its plugins below it, a line each.
	private String content(Category category, Fluctlight fluctlight) {
		PluginMessages.View view = category.texts(MESSAGES);
		List<InstalledExtension> listed = category.candidates(pluginManager);
		if (listed.isEmpty()) return texts.resolve(view.empty(), fluctlight);

		List<String> plugins = category == Category.RESCAN ? lines.waiting(listed, fluctlight) : lines.of(listed, fluctlight);

		return texts.resolve(view.description(), fluctlight) + "\n\n" + String.join("\n", plugins);
	}

	private List<Button> buttons(Category category) {
		if (!category.listsPlugins()) return List.of();

		List<InstalledExtension> listed = category.candidates(pluginManager);
		List<Button> buttons = new ArrayList<>();
		for (int i = 0; i < listed.size(); i++) {
			String payload = category.getAction() + '|' + listed.get(i).getId();
			buttons.add(interactions.createButton(ButtonStyle.SECONDARY, PluginListeners.SELECT, (i + 1) + ".", payload).getButton());
		}

		return buttons;
	}

	private List<ActionRow> toRows(List<Button> buttons, boolean showBack, Fluctlight fluctlight, Category category) {
		List<ActionRow> rows = new ArrayList<>();
		for (int i = 0; i < buttons.size(); i += BUTTONS_PER_ROW) {
			int end = Math.min(i + BUTTONS_PER_ROW, buttons.size());
			rows.add(ActionRow.of(buttons.subList(i, end)));
		}

		// The rescan view can rescan again
		if (category == Category.RESCAN) {
			rows.add(rescanRow(showBack, fluctlight));
			return rows;
		}

		if (showBack) rows.add(ActionRow.of(back(fluctlight)));

		return rows;
	}

	private ActionRow rescanRow(boolean showBack, Fluctlight fluctlight) {
		String label = texts.resolve(MESSAGES.controls().rescan(), fluctlight);
		Button rescan = interactions.createButton(ButtonStyle.PRIMARY, PluginListeners.CATEGORY, label, Category.RESCAN.getAction())
				.getButton();

		return showBack ? ActionRow.of(rescan, back(fluctlight)) : ActionRow.of(rescan);
	}

	private Button back(Fluctlight fluctlight) {
		return interactions.createButton(ButtonStyle.SUCCESS, PluginListeners.BACK, texts.resolve(WORDS.back(), fluctlight));
	}
}
