package me.whereareiam.yui.posts.embed;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.dialog.DialogField;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.posts.api.type.PostStyle;
import me.whereareiam.yui.posts.message.CommandMessages;
import me.whereareiam.yui.posts.message.GeneratedCommandMessages;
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
	private static final CommandMessages.Look MESSAGES = new GeneratedCommandMessages().embed().look();
	private static final Map<PostStyle, Message> STYLES = new EnumMap<>(Map.of(
			PostStyle.PRIMARY, MESSAGES.styles().primary(),
			PostStyle.SECONDARY, MESSAGES.styles().secondary(),
			PostStyle.SUCCESS, MESSAGES.styles().success(),
			PostStyle.WARNING, MESSAGES.styles().warning(),
			PostStyle.ERROR, MESSAGES.styles().error(),
			PostStyle.INFO, MESSAGES.styles().info()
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
		return Arrays.stream(PostStyle.values())
				.map(style -> SelectOption.of(texts.resolve(STYLES.get(style), user), style.name()).withDefault(style == draft.getStyle()))
				.toList();
	}

	@Override
	public void chosen(@NotNull EmbedDraft draft, @NotNull String value) {
		draft.setStyle(PostStyle.valueOf(value));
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
