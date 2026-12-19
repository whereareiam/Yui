package me.whereareiam.yui.common.panel.embed;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.dialog.DialogField;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.type.panel.PanelStyle;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The second page of {@code /embed}: the style from a menu, and an image link through a form.
 */
@Component
@RequiredArgsConstructor
public class LookPage implements DialogPage<EmbedDraft> {
	private static final EmbedMessages.Look MESSAGES = new GeneratedEmbedMessages().look();
	private static final Map<PanelStyle, Message> STYLES = new EnumMap<>(Map.of(
			PanelStyle.PRIMARY, MESSAGES.styles().primary(),
			PanelStyle.SECONDARY, MESSAGES.styles().secondary(),
			PanelStyle.SUCCESS, MESSAGES.styles().success(),
			PanelStyle.WARNING, MESSAGES.styles().warning(),
			PanelStyle.ERROR, MESSAGES.styles().error(),
			PanelStyle.INFO, MESSAGES.styles().info()
	));
	private static final String IMAGE = "image";
	private static final int LINK = 512;

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull MessageEmbed show(@NotNull EmbedDraft draft, @NotNull Fluctlight user) {
		return draft.getStyle().embed(embeds)
				.setTitle(texts.resolve(MESSAGES.title(), user))
				.setDescription(texts.resolve(MESSAGES.description(), user))
				.build();
	}

	@Override
	public @NotNull List<SelectOption> choices(@NotNull EmbedDraft draft, @NotNull Fluctlight user) {
		return Arrays.stream(PanelStyle.values())
				.map(style -> SelectOption.of(texts.resolve(STYLES.get(style), user), style.name()).withDefault(style == draft.getStyle()))
				.toList();
	}

	@Override
	public void chosen(@NotNull EmbedDraft draft, @NotNull List<String> values) {
		draft.setStyle(PanelStyle.valueOf(values.getFirst()));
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
}
