package me.whereareiam.yui.rooms.panel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.message.embed.ChosenEmbed;
import me.whereareiam.yui.api.message.embed.EmbedChoice;
import me.whereareiam.yui.api.message.embed.EmbedChoices;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.channel.RoomTexts;
import me.whereareiam.yui.rooms.message.GeneratedPanelMessages;
import me.whereareiam.yui.rooms.message.PanelMessages;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.type.Admission;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * A room's setup as an embed: on its panel, with its owner and lock, in the server's language, since everyone in the
 * room reads it; and as the preview of its Settings, in the owner's. The panel is drawn with the embed {@code rooms.yml}
 * chooses under {@code embeds.panel}, which may insert {@code {name}}, {@code {owner}}, {@code {limit}},
 * {@code {admission}} and {@code {leaving}}.
 */
@Component
@RequiredArgsConstructor
public class RoomView implements EmbedChoices {
	private static final PanelMessages.Fields FIELDS = new GeneratedPanelMessages().fields();
	private static final Words WORDS = new GeneratedWords();

	private static final Set<String> VALUES = Set.of("name", "owner", "limit", "admission", "leaving");

	private final @NotNull ObjectProvider<RoomSettings> settings;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull RoomTexts words;

	@Override
	public @NotNull List<EmbedChoice> choices() {
		return List.of(new EmbedChoice("rooms.yml: embeds.panel", settings.getObject().getEmbeds().getPanel(), VALUES));
	}

	/**
	 * @param room a room
	 * @return its panel's embed, as the room is now
	 */
	public @NotNull MessageEmbed panel(@NotNull Room room) {
		Setup setup = room.setup();
		String owner = texts.resolve(FIELDS.owner("<@" + room.owner() + ">"));
		String description = room.getKept().isLocked() ? owner + "\n\n" + texts.resolve(FIELDS.locked()) : owner;

		String name = words.name(setup, words.memberName(room.owner()));
		String admission = words.admission(setup);
		String leaving = words.departure(setup.getDeparture(), setup.getHeir());
		MessageEmbed own = fields(new EmbedBuilder(), setup, texts::resolve, admission, leaving)
				.setTitle(name)
				.setDescription(description)
				.build();

		return embeds.of(ChosenEmbed.builder()
				.embed(settings.getObject().getEmbeds().getPanel())
				.value("name", Value.text(name))
				.value("owner", Value.text("<@" + room.owner() + ">"))
				.value("limit", Value.text(limit(setup, texts::resolve)))
				.value("admission", Value.text(admission))
				.value("leaving", Value.text(leaving))
				.own(own)
				.build()).build();
	}

	/**
	 * @param setup  the setup the owner's answers make
	 * @param title  the room's name with it
	 * @param reader the owner
	 * @return the preview of the room's Settings, in the owner's language
	 */
	public @NotNull EmbedBuilder settings(@NotNull Setup setup, @NotNull String title, @NotNull Fluctlight reader) {
		String departure = words.departure(setup.getDeparture(), setup.getHeir(), reader);

		return fields(embeds.primary(), setup, message -> texts.resolve(message, reader), words.admission(setup, reader), departure)
				.setTitle(title);
	}

	/**
	 * @param owner a room's owner
	 * @return the head of the menu that deletes one of their presets, in their language
	 */
	public @NotNull MessageEmbed deleting(@NotNull Fluctlight owner) {
		return embeds.info().setDescription(texts.resolve(new GeneratedPanelMessages().presets().deletePicker(), owner)).build();
	}

	private EmbedBuilder fields(EmbedBuilder embed, Setup setup, Function<Message, String> resolve, String admission, String departure) {
		embed.addField(resolve.apply(FIELDS.limit()), limit(setup, resolve), true)
				.addField(resolve.apply(FIELDS.admission()), admission, true)
				.addField(resolve.apply(FIELDS.leaving()), departure, true);
		if (setup.getAdmission() != Admission.EVERYONE)
			embed.addField(resolve.apply(FIELDS.visible()), resolve.apply(setup.isVisible() ? WORDS.yes() : WORDS.no()), true);

		return embed;
	}

	private static String limit(Setup setup, Function<Message, String> resolve) {
		return setup.getLimit() == 0 ? resolve.apply(FIELDS.unlimited()) : String.valueOf(setup.getLimit());
	}
}
