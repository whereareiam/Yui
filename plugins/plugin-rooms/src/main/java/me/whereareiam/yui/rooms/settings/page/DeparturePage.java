package me.whereareiam.yui.rooms.settings.page;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.channel.RoomTexts;
import me.whereareiam.yui.rooms.message.GeneratedSettingsMessages;
import me.whereareiam.yui.rooms.message.SettingsMessages;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.settings.SettingsDraft;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The last page of Settings: what happens to the room when its owner leaves and others stay, with a choice to pass it
 * to each member in it.
 */
@Order(6)
@Component
@RequiredArgsConstructor
public class DeparturePage implements DialogPage<SettingsDraft> {
	static final String TO = "to:";
	private static final int LABEL = 100;
	private static final SettingsMessages.DeparturePage MESSAGES = new GeneratedSettingsMessages().departure();
	private static final Map<Departure, Message> CHOICES = new EnumMap<>(Map.of(
			Departure.KEEP, MESSAGES.keep(),
			Departure.PASS_ON, MESSAGES.passOn(),
			Departure.CLOSE, MESSAGES.close(),
			Departure.ASK, MESSAGES.ask()
	));

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull RoomTexts words;
	private final @NotNull ObjectProvider<RoomSettings> settings;

	@Override
	public @NotNull MessageEmbed show(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		Departure leaving = settings.getObject().getDefaults().getLeaving();
		String fallback = words.departure(leaving, 0, user);

		return embeds.primary()
				.setTitle(texts.resolve(MESSAGES.title(), user))
				.setDescription(texts.resolve(MESSAGES.description(fallback), user))
				.build();
	}

	@Override
	public @NotNull List<SelectOption> choices(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		Setup setup = draft.getSetup();
		List<SelectOption> options = new ArrayList<>();
		CHOICES.forEach((departure, name) ->
				options.add(SelectOption.of(texts.resolve(name, user), departure.name()).withDefault(setup.getDeparture() == departure)));
		draft.getChoices().getHeirs().entrySet().stream()
				.limit(StringSelectMenu.OPTIONS_MAX_AMOUNT - options.size())
				.forEach(heir -> {
					String label = shorten(texts.resolve(MESSAGES.passTo(heir.getValue()), user));
					boolean named = setup.getDeparture() == Departure.PASS_TO && setup.getHeir() == heir.getKey();
					options.add(SelectOption.of(label, TO + heir.getKey()).withDefault(named));
				});

		return options;
	}

	@Override
	public void chosen(@NotNull SettingsDraft draft, @NotNull List<String> values) {
		String value = values.getFirst();
		if (value.startsWith(TO)) {
			long heir = Long.parseLong(value.substring(TO.length()));
			draft.change(setup -> setup.departure(Departure.PASS_TO).heir(heir));
			return;
		}

		Departure departure = Departure.valueOf(value);
		draft.change(setup -> setup.departure(departure).heir(0));
	}

	private static String shorten(String label) {
		return label.length() <= LABEL ? label : label.substring(0, LABEL - 1) + "…";
	}
}
