package me.whereareiam.yui.common.panel.embed.page;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.dialog.DialogField;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.common.panel.embed.EmbedDraft;
import me.whereareiam.yui.common.panel.embed.EmbedMessages;
import me.whereareiam.yui.common.panel.embed.EmbedStyles;
import me.whereareiam.yui.common.panel.embed.GeneratedEmbedMessages;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * The second page of {@code /embed}: the style from a menu, and an image link through a form.
 */
@Component
@RequiredArgsConstructor
public class LookPage implements DialogPage<EmbedDraft> {
	private static final EmbedMessages.Look MESSAGES = new GeneratedEmbedMessages().look();
	private static final Map<String, Message> STYLES = Map.of(
			"primary", MESSAGES.styles().primary(),
			"secondary", MESSAGES.styles().secondary(),
			"success", MESSAGES.styles().success(),
			"warning", MESSAGES.styles().warning(),
			"error", MESSAGES.styles().error(),
			"info", MESSAGES.styles().info()
	);
	private static final String IMAGE = "image";
	private static final int LINK = 512;

	private final @NotNull TextService texts;
	private final @NotNull EmbedStyles styles;

	@Override
	public @NotNull MessageEmbed show(@NotNull EmbedDraft draft, @NotNull Fluctlight user) {
		return styles.embed(draft.getStyle())
				.setTitle(texts.resolve(MESSAGES.title(), user))
				.setDescription(texts.resolve(MESSAGES.description(), user))
				.build();
	}

	@Override
	public @NotNull List<SelectOption> choices(@NotNull EmbedDraft draft, @NotNull Fluctlight user) {
		return styles.names().stream()
				.map(style -> SelectOption.of(label(style, user), style).withDefault(style.equals(draft.getStyle())))
				.toList();
	}

	@Override
	public void chosen(@NotNull EmbedDraft draft, @NotNull List<String> values) {
		draft.setStyle(values.getFirst());
	}

	@Override
	public @NotNull List<DialogField> fields(@NotNull EmbedDraft draft, @NotNull Fluctlight user) {
		return List.of(DialogField.builder()
				.id(IMAGE)
				.label(texts.resolve(MESSAGES.imageField(), user))
				.value(draft.getImage())
				.maxLength(LINK)
				.build());
	}

	@Override
	public void answered(@NotNull EmbedDraft draft, @NotNull Map<String, String> values) {
		draft.setImage(values.get(IMAGE));
	}

	@Override
	public boolean complete(@NotNull EmbedDraft draft) {
		return draft.imageValid();
	}

	// Yui's own kinds have names in every language; an embed of the file's own is shown as the file names it.
	private String label(String style, Fluctlight user) {
		Message name = STYLES.get(style);

		return name == null ? style : texts.resolve(name, user);
	}
}
