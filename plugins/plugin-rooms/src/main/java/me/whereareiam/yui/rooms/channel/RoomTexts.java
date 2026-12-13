package me.whereareiam.yui.rooms.channel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.language.LanguageNames;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.rooms.message.GeneratedRoomMessages;
import me.whereareiam.yui.rooms.message.RoomMessages;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * How rooms are put in words: a room's name and a member's in the server's language, and who may join and what happens
 * when the owner leaves, in the server's language for what everyone in a room reads, or in a member's for them alone.
 */
@Component
@RequiredArgsConstructor
public class RoomTexts {
	private static final RoomMessages MESSAGES = new GeneratedRoomMessages();

	private final @NotNull TextService texts;
	private final @NotNull LanguageNames languages;
	private final @NotNull HomeGuild home;

	/**
	 * @param setup the room's setup
	 * @param owner the room's owner's name
	 * @return the channel's name, in the server's language
	 */
	public @NotNull String name(@NotNull Setup setup, @NotNull String owner) {
		return texts.resolve(MESSAGES.name(setup.getName() == null ? owner : setup.getName()));
	}

	/**
	 * @param member a member, by user id
	 * @return the name the member goes by in Yui's guild, or their id when Yui does not know them
	 */
	public @NotNull String memberName(long member) {
		Guild guild = home.guild();
		Member found = guild == null ? null : guild.getMemberById(member);

		return found != null ? found.getEffectiveName() : String.valueOf(member);
	}

	/**
	 * @param setup a setup
	 * @return who may join, in the server's language
	 */
	public @NotNull String admission(@NotNull Setup setup) {
		return admission(setup, texts::resolve, languages::name);
	}

	/**
	 * @param setup  a setup
	 * @param reader who reads it
	 * @return who may join, in the reader's language
	 */
	public @NotNull String admission(@NotNull Setup setup, @NotNull Fluctlight reader) {
		return admission(setup, message -> texts.resolve(message, reader), language -> languages.name(language, reader));
	}

	/**
	 * @param departure what happens when the owner leaves
	 * @param heir      the member of {@link Departure#PASS_TO}, by user id
	 * @return what happens, in the server's language
	 */
	public @NotNull String departure(@NotNull Departure departure, long heir) {
		return texts.resolve(departureText(departure, heir));
	}

	/**
	 * @param departure what happens when the owner leaves
	 * @param heir      the member of {@link Departure#PASS_TO}, by user id
	 * @param reader    who reads it
	 * @return what happens, in the reader's language
	 */
	public @NotNull String departure(@NotNull Departure departure, long heir, @NotNull Fluctlight reader) {
		return texts.resolve(departureText(departure, heir), reader);
	}

	// Who may join, with the roles as mentions and the languages by name.
	private static String admission(Setup setup, Function<Message, String> resolve, Function<DiscordLocale, String> language) {
		RoomMessages.Admissions words = MESSAGES.admissions();
		return switch (setup.getAdmission()) {
			case EVERYONE -> resolve.apply(words.everyone());
			case ROLES -> resolve.apply(words.rolesOf(setup.getRoles().stream()
					.map(role -> "<@&" + role + ">").collect(Collectors.joining(", "))));
			case LANGUAGES -> resolve.apply(words.languagesOf(setup.getLanguages().stream()
					.map(language).sorted().collect(Collectors.joining(", "))));
			case INVITED -> resolve.apply(words.invited());
		};
	}

	private static Message departureText(Departure departure, long heir) {
		RoomMessages.Departures words = MESSAGES.departures();
		return switch (departure) {
			case KEEP -> words.keep();
			case PASS_ON -> words.passOn();
			case PASS_TO -> words.passTo("<@" + heir + ">");
			case CLOSE -> words.close();
			case ASK -> words.ask();
		};
	}
}
