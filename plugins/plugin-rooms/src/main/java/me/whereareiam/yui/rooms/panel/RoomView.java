package me.whereareiam.yui.rooms.panel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.channel.RoomTexts;
import me.whereareiam.yui.rooms.message.GeneratedPanelMessages;
import me.whereareiam.yui.rooms.message.PanelMessages;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.type.Admission;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.function.Function;

/**
 * A room's setup as an embed: on its panel, with its owner and lock, in the server's language, since everyone in the
 * room reads it; and as the preview of its Settings, in the owner's.
 */
@Component
@RequiredArgsConstructor
public class RoomView {
	private static final PanelMessages.Fields FIELDS = new GeneratedPanelMessages().fields();
	private static final Words WORDS = new GeneratedWords();

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull RoomTexts words;

	/**
	 * @param room a room
	 * @return its panel's embed, as the room is now
	 */
	public @NotNull MessageEmbed panel(@NotNull Room room) {
		Setup setup = room.setup();
		String owner = texts.resolve(FIELDS.owner("<@" + room.owner() + ">"));
		String description = room.getKept().isLocked() ? owner + "\n\n" + texts.resolve(FIELDS.locked()) : owner;
		EmbedBuilder embed = fields(setup, texts::resolve, words.admission(setup), words.departure(setup.getDeparture(), setup.getHeir()))
				.setTitle(words.name(setup, words.memberName(room.owner())))
				.setDescription(description);

		return embed.build();
	}

	/**
	 * @param setup  the setup the owner's answers make
	 * @param title  the room's name with it
	 * @param reader the owner
	 * @return the preview of the room's Settings, in the owner's language
	 */
	public @NotNull EmbedBuilder settings(@NotNull Setup setup, @NotNull String title, @NotNull Fluctlight reader) {
		String departure = words.departure(setup.getDeparture(), setup.getHeir(), reader);

		return fields(setup, message -> texts.resolve(message, reader), words.admission(setup, reader), departure).setTitle(title);
	}

	/**
	 * @param owner a room's owner
	 * @return the head of the menu that deletes one of their presets, in their language
	 */
	public @NotNull MessageEmbed deleting(@NotNull Fluctlight owner) {
		return embeds.info().setDescription(texts.resolve(new GeneratedPanelMessages().presets().deletePicker(), owner)).build();
	}

	private EmbedBuilder fields(Setup setup, Function<Message, String> resolve, String admission, String departure) {
		String limit = setup.getLimit() == 0 ? resolve.apply(FIELDS.unlimited()) : String.valueOf(setup.getLimit());
		EmbedBuilder embed = embeds.primary()
				.addField(resolve.apply(FIELDS.limit()), limit, true)
				.addField(resolve.apply(FIELDS.admission()), admission, true)
				.addField(resolve.apply(FIELDS.leaving()), departure, true);
		if (setup.getAdmission() != Admission.EVERYONE)
			embed.addField(resolve.apply(FIELDS.visible()), resolve.apply(setup.isVisible() ? WORDS.yes() : WORDS.no()), true);

		return embed;
	}
}
