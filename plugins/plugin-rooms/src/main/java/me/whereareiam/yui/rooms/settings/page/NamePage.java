package me.whereareiam.yui.rooms.settings.page;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogField;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.channel.RoomTexts;
import me.whereareiam.yui.rooms.message.GeneratedSettingsMessages;
import me.whereareiam.yui.rooms.message.SettingsMessages;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.settings.SettingsDraft;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * The first page of Settings: what follows the dot in the room's name, and the most members it holds.
 */
@Order(1)
@Component
@RequiredArgsConstructor
public class NamePage implements DialogPage<SettingsDraft> {
	static final String NAME = "name";
	static final String LIMIT = "limit";
	private static final SettingsMessages MESSAGES = new GeneratedSettingsMessages();

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull RoomTexts words;

	@Override
	public @NotNull MessageEmbed show(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		SettingsMessages.NamePage page = MESSAGES.name();
		String name = words.name(draft.getSetup(), draft.getChoices().getOwnerName());
		EmbedBuilder embed = embeds.primary()
				.setTitle(texts.resolve(page.title(), user))
				.setDescription(texts.resolve(page.description(name), user));
		if (draft.getBadLimit() != null) embed.addField("⚠", texts.resolve(MESSAGES.badLimit(), user), false);

		return embed.build();
	}

	@Override
	public @NotNull List<DialogField> fields(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		SettingsMessages.NamePage page = MESSAGES.name();
		String limit = draft.getBadLimit() != null ? draft.getBadLimit() : String.valueOf(draft.getSetup().getLimit());

		return List.of(
				DialogField.builder().id(NAME).label(texts.resolve(page.nameField(), user)).value(draft.getSetup().getName())
						.maxLength(Setup.NAME_LENGTH).build(),
				DialogField.builder().id(LIMIT).label(texts.resolve(page.limitField(), user)).value(limit)
						.required(true).maxLength(3).build()
		);
	}

	@Override
	public void answered(@NotNull SettingsDraft draft, @NotNull Map<String, String> values) {
		draft.change(setup -> setup.name(Setup.cleanName(values.get(NAME))));

		String limit = values.getOrDefault(LIMIT, "").strip();
		try {
			int parsed = Integer.parseInt(limit);
			if (parsed < 0 || parsed > Setup.MOST_MEMBERS) throw new NumberFormatException(limit);

			draft.change(setup -> setup.limit(parsed));
			draft.setBadLimit(null);
		} catch (NumberFormatException failure) {
			draft.setBadLimit(limit);
		}
	}

	@Override
	public boolean complete(@NotNull SettingsDraft draft) {
		return draft.getBadLimit() == null;
	}
}
