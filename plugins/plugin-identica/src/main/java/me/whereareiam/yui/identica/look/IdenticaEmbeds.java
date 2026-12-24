package me.whereareiam.yui.identica.look;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.ChosenEmbed;
import me.whereareiam.yui.api.message.embed.EmbedChoice;
import me.whereareiam.yui.api.message.embed.EmbedChoices;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.identica.config.IdenticaSettings;
import me.whereareiam.yui.identica.config.MessageEmbeds;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Draws the messages whose embed {@code settings.yml} chooses, each a {@link Kind} with the values it may insert.
 */
@Component
@RequiredArgsConstructor
class IdenticaEmbeds implements EmbedChoices {
	private static final Content WRITTEN = Content.of("{text}");

	private final @NotNull ObjectProvider<IdenticaSettings> settings;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull List<EmbedChoice> choices() {
		MessageEmbeds chosen = settings.getObject().getEmbeds();

		return Arrays.stream(Kind.values())
				.map(kind -> new EmbedChoice("settings.yml: embeds." + kind.setting, kind.embed.apply(chosen), kind.values))
				.toList();
	}

	/**
	 * @param kind   what the message is
	 * @param own    what it says where the chosen embed sets nothing
	 * @param values the values the embed may insert, by the names the kind lists
	 * @param reader who reads it, by id
	 * @return the message's embed, in the reader's language
	 */
	@NotNull MessageEmbed draw(@NotNull Kind kind, @NotNull EmbedBuilder own, @NotNull Map<String, String> values, long reader) {
		ChosenEmbed.ChosenEmbedBuilder message = ChosenEmbed.builder()
				.embed(kind.embed.apply(settings.getObject().getEmbeds()))
				.own(own.build())
				.language(texts.language(reader));
		values.forEach((name, value) -> message.value(name, Value.text(value)));

		return embeds.of(message.build()).build();
	}

	/**
	 * @param text a name as someone wrote it
	 * @return the same for an embed, where none of its characters is read as markdown
	 */
	@NotNull String written(@NotNull String text) {
		return texts.resolve(WRITTEN, Map.of("text", Value.text(text)));
	}

	/**
	 * The messages whose embed is chosen, the setting below {@code embeds} that does and the values each gives.
	 */
	@RequiredArgsConstructor
	enum Kind {
		OVERVIEW("account.overview", chosen -> chosen.getAccount().getOverview(), Set.of("account", "head", "network")),
		BLOCKED("account.blocked", chosen -> chosen.getAccount().getBlocked(), Set.of("account", "head", "network")),
		PASSWORD("account.password", chosen -> chosen.getAccount().getPassword(), Set.of("account", "code", "until")),
		QUESTION("login.question", chosen -> chosen.getLogin().getQuestion(), Set.of("account", "address", "network", "asked")),
		CONFIRMED("login.confirmed", chosen -> chosen.getLogin().getConfirmed(), Set.of("account", "network", "at")),
		REFUSED("login.refused", chosen -> chosen.getLogin().getRefused(), Set.of("account", "network", "at"));

		private final @NotNull String setting;
		private final @NotNull Function<MessageEmbeds, Embed> embed;
		private final @NotNull Set<String> values;
	}
}
