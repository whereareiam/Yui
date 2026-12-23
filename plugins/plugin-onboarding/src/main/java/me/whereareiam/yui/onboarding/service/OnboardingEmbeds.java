package me.whereareiam.yui.onboarding.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.language.LanguageNames;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.ChosenEmbed;
import me.whereareiam.yui.api.message.embed.EmbedChoice;
import me.whereareiam.yui.api.message.embed.EmbedChoices;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.onboarding.message.GeneratedJourneyMessages;
import me.whereareiam.yui.onboarding.message.GeneratedSettingsMessages;
import me.whereareiam.yui.onboarding.message.JourneyMessages;
import me.whereareiam.yui.onboarding.message.SettingsMessages;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * Onboarding's messages, each drawn with the embed {@code settings.yml} chooses for it under {@code embeds}, which may
 * insert the member as {@code {member}}, and in the first step their language as {@code {language}}.
 */
@Component
@RequiredArgsConstructor
public class OnboardingEmbeds implements EmbedChoices {
	private static final JourneyMessages JOURNEY = new GeneratedJourneyMessages();
	private static final SettingsMessages.Welcome WELCOME = new GeneratedSettingsMessages().welcome();
	private static final String MEMBER = "member";
	private static final String LANGUAGE = "language";

	private final @NotNull ObjectProvider<OnboardingSettings> settings;
	private final @NotNull TextService texts;
	private final @NotNull LanguageNames names;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull List<EmbedChoice> choices() {
		OnboardingSettings.MessageEmbeds chosen = chosen();

		return List.of(
				new EmbedChoice("settings.yml: embeds.start", chosen.getStart(), Set.of(MEMBER, LANGUAGE)),
				new EmbedChoice("settings.yml: embeds.languages", chosen.getLanguages(), Set.of(MEMBER)),
				new EmbedChoice("settings.yml: embeds.end", chosen.getEnd(), Set.of(MEMBER)),
				new EmbedChoice("settings.yml: embeds.welcome", chosen.getWelcome(), Set.of(MEMBER))
		);
	}

	/**
	 * @param member the member
	 * @param known  whether they chose their language before this conversation
	 * @return the first step, in their language
	 */
	public @NotNull MessageEmbed start(@NotNull Fluctlight member, boolean known) {
		String language = names.name(member.getPrimaryLanguage(), member);
		Message description = known
				? JOURNEY.welcome().known(member.getAsMention(), language)
				: JOURNEY.welcome().description(member.getAsMention());

		return embeds.of(chosen(chosen().getStart(), member.getAsMention(), member.getPrimaryLanguage())
				.value(LANGUAGE, Value.text(language))
				.own(own(texts.resolve(JOURNEY.welcome().title(), member), texts.resolve(description, member)).build())
				.build()).build();
	}

	/**
	 * @param member the member
	 * @return the step that asks which other languages they speak, in their language
	 */
	public @NotNull MessageEmbed languages(@NotNull Fluctlight member) {
		String title = texts.resolve(JOURNEY.languages().title(), member);
		String description = texts.resolve(JOURNEY.languages().description(member.getAsMention()), member);

		return embeds.of(chosen(chosen().getLanguages(), member.getAsMention(), member.getPrimaryLanguage())
				.own(own(title, description).build())
				.build()).build();
	}

	/**
	 * @param member the member's id
	 * @return the last message of their conversation, in their language
	 */
	public @NotNull MessageEmbed end(long member) {
		String title = texts.resolve(JOURNEY.end().title(), member);
		String description = texts.resolve(JOURNEY.end().description(mention(member)), member);

		return embeds.of(chosen(chosen().getEnd(), mention(member), texts.language(member))
				.own(own(title, description).build())
				.build()).build();
	}

	/**
	 * @param member   the member's id
	 * @param language the language of the channel they are welcomed in; null for Yui's default locale
	 * @param now      when they are welcomed
	 * @return their public welcome
	 */
	public @NotNull MessageEmbed welcome(long member, @Nullable DiscordLocale language, @NotNull Instant now) {
		String title = text(WELCOME.title(), language);
		String description = text(WELCOME.description(mention(member)), language);

		return embeds.of(chosen(chosen().getWelcome(), mention(member), language)
				.own(own(title, description).setTimestamp(now).build())
				.build()).build();
	}

	private OnboardingSettings.MessageEmbeds chosen() {
		return settings.getObject().getEmbeds();
	}

	private String text(Message message, @Nullable DiscordLocale language) {
		return language == null ? texts.resolve(message) : texts.resolve(message, language);
	}

	private static ChosenEmbed.ChosenEmbedBuilder chosen(Embed embed, String mention, @Nullable DiscordLocale language) {
		return ChosenEmbed.builder().embed(embed).value(MEMBER, Value.text(mention)).language(language);
	}

	private static EmbedBuilder own(String title, String description) {
		return new EmbedBuilder().setTitle(title).setDescription(description);
	}

	private static String mention(long member) {
		return "<@" + member + ">";
	}
}
