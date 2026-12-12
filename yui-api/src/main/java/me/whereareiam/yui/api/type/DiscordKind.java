package me.whereareiam.yui.api.type;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.AtlasKind;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * The kinds of thing Discord has that Atlas names in Yui itself.
 */
@RequiredArgsConstructor
public enum DiscordKind implements AtlasKind {
	ROLE("role", "roles"),
	CATEGORY("category", "categories"),
	CHANNEL("channel", "channels"),
	USER("user", "users"),
	EMOJI("emoji", "emojis");

	private final @NotNull String singular;
	private final @NotNull String plural;

	@Override
	public @NotNull String singular() {
		return singular;
	}

	@Override
	public @NotNull String plural() {
		return plural;
	}

	@Override
	public @NotNull Optional<String> describe(@NotNull Guild guild, long id) {
		return switch (this) {
			case ROLE -> Optional.ofNullable(guild.getRoleById(id)).map(role -> "@" + role.getName());
			case CATEGORY -> Optional.ofNullable(guild.getCategoryById(id)).map(GuildChannel::getName);
			case CHANNEL -> Optional.ofNullable(guild.getGuildChannelById(id))
					.filter(channel -> channel.getType() != ChannelType.CATEGORY)
					.map(channel -> "#" + channel.getName());
			case USER -> Optional.ofNullable(guild.getMemberById(id)).map(member -> member.getUser().getName());
			case EMOJI -> Optional.ofNullable(guild.getEmojiById(id)).map(emoji -> ":" + emoji.getName() + ":");
		};
	}
}
