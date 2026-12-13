package me.whereareiam.yui.onboarding.model;

import lombok.Value;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Where a member is welcomed, and in which language.
 */
@Value
public class WelcomeTarget {
	@NotNull GuildMessageChannel channel;

	/**
	 * The language of the channel's chat, or {@code null} for Yui's locale.
	 */
	@Nullable DiscordLocale language;
}
