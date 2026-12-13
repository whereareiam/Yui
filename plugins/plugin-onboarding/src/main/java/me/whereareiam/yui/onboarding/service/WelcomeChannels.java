package me.whereareiam.yui.onboarding.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.model.WelcomeTarget;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

/**
 * Where a member is welcomed, by {@code settings.yml}'s {@code welcome}: the chat of their primary language, in that
 * language, or else the fallback {@code channel}, in Yui's locale.
 */
@Component
@RequiredArgsConstructor
public class WelcomeChannels {
	private final @NotNull ObjectProvider<OnboardingSettings> settings;
	private final @NotNull FluctlightService fluctlights;
	private final @NotNull Atlas atlas;
	private final @NotNull HomeGuild home;

	/**
	 * @param member the member's user id
	 * @return where they are welcomed, empty when {@code welcome} names no channel for them or it is not found
	 */
	public @NotNull Optional<WelcomeTarget> of(long member) {
		OnboardingSettings.Welcome welcome = settings.getObject().getWelcome();
		DiscordLocale language = fluctlights.get(member).map(Fluctlight::getPrimaryLanguage).orElse(null);
		ChannelRef own = language == null ? null : welcome.getLanguages().get(language);
		if (own != null) return channel(own).map(channel -> new WelcomeTarget(channel, language));

		return Optional.ofNullable(welcome.getChannel()).flatMap(this::channel).map(channel -> new WelcomeTarget(channel, null));
	}

	private Optional<GuildMessageChannel> channel(ChannelRef ref) {
		Guild guild = home.guild();
		if (guild == null) return Optional.empty();

		return atlas.ids(ref).stream().map(id -> guild.getChannelById(GuildMessageChannel.class, id)).filter(Objects::nonNull).findFirst();
	}
}
