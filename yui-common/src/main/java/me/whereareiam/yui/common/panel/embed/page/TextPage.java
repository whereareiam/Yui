package me.whereareiam.yui.common.panel.embed.page;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogField;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.common.panel.embed.EmbedDraft;
import me.whereareiam.yui.common.panel.embed.EmbedMessages;
import me.whereareiam.yui.common.panel.embed.GeneratedEmbedMessages;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * The first page of {@code /embed}: the title and the text, through a form.
 */
@Component
@RequiredArgsConstructor
public class TextPage implements DialogPage<EmbedDraft> {
	private static final EmbedMessages.Text MESSAGES = new GeneratedEmbedMessages().text();
	private static final String TITLE = "title";
	private static final String TEXT = "text";

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull MessageEmbed show(@NotNull EmbedDraft draft, @NotNull Fluctlight user) {
		return embeds.primary()
				.setTitle(texts.resolve(MESSAGES.title(), user))
				.setDescription(texts.resolve(MESSAGES.description(), user))
				.build();
	}

	@Override
	public @NotNull List<DialogField> fields(@NotNull EmbedDraft draft, @NotNull Fluctlight user) {
		return List.of(
				DialogField.builder()
						.id(TITLE)
						.label(texts.resolve(MESSAGES.titleField(), user))
						.value(draft.getTitle())
						.maxLength(MessageEmbed.TITLE_MAX_LENGTH)
						.build(),
				DialogField.builder()
						.id(TEXT)
						.label(texts.resolve(MESSAGES.textField(), user))
						.paragraph(true)
						.required(true)
						.value(draft.getText())
						.build()
		);
	}

	@Override
	public void answered(@NotNull EmbedDraft draft, @NotNull Map<String, String> values) {
		draft.setTitle(values.get(TITLE));
		draft.setText(values.get(TEXT));
	}

	@Override
	public boolean complete(@NotNull EmbedDraft draft) {
		return draft.getText() != null && !draft.getText().isBlank();
	}
}
