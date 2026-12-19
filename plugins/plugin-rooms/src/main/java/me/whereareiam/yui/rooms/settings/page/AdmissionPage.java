package me.whereareiam.yui.rooms.settings.page;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.message.GeneratedRoomMessages;
import me.whereareiam.yui.rooms.message.GeneratedSettingsMessages;
import me.whereareiam.yui.rooms.message.RoomMessages;
import me.whereareiam.yui.rooms.message.SettingsMessages;
import me.whereareiam.yui.rooms.settings.SettingsDraft;
import me.whereareiam.yui.rooms.type.Admission;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The page of Settings that picks who may join, one rule at a time.
 */
@Order(2)
@Component
@RequiredArgsConstructor
public class AdmissionPage implements DialogPage<SettingsDraft> {
	private static final SettingsMessages.AdmissionPage MESSAGES = new GeneratedSettingsMessages().admission();
	private static final RoomMessages.Admissions ADMISSIONS = new GeneratedRoomMessages().admissions();
	private static final Map<Admission, Message> NAMES = new EnumMap<>(Map.of(
			Admission.EVERYONE, ADMISSIONS.everyone(),
			Admission.ROLES, ADMISSIONS.roles(),
			Admission.LANGUAGES, ADMISSIONS.languages(),
			Admission.INVITED, ADMISSIONS.invited()
	));

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull MessageEmbed show(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		return embeds.primary()
				.setTitle(texts.resolve(MESSAGES.title(), user))
				.setDescription(texts.resolve(MESSAGES.description(), user))
				.build();
	}

	@Override
	public @NotNull List<SelectOption> choices(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		return Arrays.stream(Admission.values())
				.map(admission -> SelectOption.of(texts.resolve(NAMES.get(admission), user), admission.name())
						.withDefault(admission == draft.getSetup().getAdmission()))
				.toList();
	}

	@Override
	public void chosen(@NotNull SettingsDraft draft, @NotNull List<String> values) {
		Admission admission = Admission.valueOf(values.getFirst());
		draft.change(setup -> setup.admission(admission));
	}
}
