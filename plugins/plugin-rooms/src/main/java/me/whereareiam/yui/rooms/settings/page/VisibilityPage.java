package me.whereareiam.yui.rooms.settings.page;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.message.GeneratedSettingsMessages;
import me.whereareiam.yui.rooms.message.SettingsMessages;
import me.whereareiam.yui.rooms.settings.SettingsDraft;
import me.whereareiam.yui.rooms.type.Admission;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The page of Settings that picks whether members who may not join still see the room, for a room not open to
 * everyone.
 */
@Order(5)
@Component
@RequiredArgsConstructor
public class VisibilityPage implements DialogPage<SettingsDraft> {
	static final String SHOWN = "shown";
	static final String HIDDEN = "hidden";
	private static final SettingsMessages.VisibilityPage MESSAGES = new GeneratedSettingsMessages().visibility();

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public boolean applies(@NotNull SettingsDraft draft) {
		return draft.getSetup().getAdmission() != Admission.EVERYONE;
	}

	@Override
	public @NotNull MessageEmbed show(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		return embeds.primary()
				.setTitle(texts.resolve(MESSAGES.title(), user))
				.setDescription(texts.resolve(MESSAGES.description(), user))
				.build();
	}

	@Override
	public @NotNull List<SelectOption> choices(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		boolean visible = draft.getSetup().isVisible();
		return List.of(
				SelectOption.of(texts.resolve(MESSAGES.shown(), user), SHOWN).withDefault(visible),
				SelectOption.of(texts.resolve(MESSAGES.hidden(), user), HIDDEN).withDefault(!visible)
		);
	}

	@Override
	public void chosen(@NotNull SettingsDraft draft, @NotNull List<String> values) {
		boolean visible = SHOWN.equals(values.getFirst());
		draft.change(setup -> setup.visible(visible));
	}
}
