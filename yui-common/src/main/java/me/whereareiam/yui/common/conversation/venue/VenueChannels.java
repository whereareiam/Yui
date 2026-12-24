package me.whereareiam.yui.common.conversation.venue;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.authority.access.DefaultChannelAccess;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.requests.restaction.ChannelAction;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * The channels of channel and voice conversations: made in the category the call names, or the first of its type's
 * categories with room (Discord allows 50 channels each), shut to everyone but Yui until Authority keeps them, and
 * deleted when they close.
 */
@Component
@RequiredArgsConstructor
public class VenueChannels {
	private static final int CATEGORY_LIMIT = 50;

	private final @NotNull HomeGuild home;
	private final @NotNull Atlas atlas;

	/**
	 * @param categories the categories to try, in order: the file's, or the one a call names
	 * @return the first with room
	 */
	public @NotNull Optional<Category> category(@NotNull List<CategoryRef> categories) {
		return categories.stream()
				.flatMap(category -> atlas.ids(category).stream())
				.map(id -> home.channel(Category.class, id))
				.filter(Objects::nonNull)
				.filter(category -> category.getChannels().size() < CATEGORY_LIMIT)
				.findFirst();
	}

	/**
	 * Shuts a channel being made to everyone but Yui, who keeps what it needs to manage it and what everyone is denied:
	 * Discord lets Yui give the people it lets in only what it has there itself.
	 *
	 * @param action the channel being made
	 * @param guild  its server
	 * @param denied what {@code @everyone} is denied, such as seeing and joining it
	 * @return the action
	 */
	public static <T extends GuildChannel> @NotNull ChannelAction<T> shut(
			@NotNull ChannelAction<T> action,
			@NotNull Guild guild,
			@NotNull Set<Permission> denied
	) {
		Set<Permission> self = EnumSet.copyOf(DefaultChannelAccess.SELF);
		self.addAll(denied);

		return action
				.addRolePermissionOverride(guild.getPublicRole().getIdLong(), null, denied)
				.addMemberPermissionOverride(guild.getSelfMember().getIdLong(), self, null);
	}

	/**
	 * @param channel a channel Authority keeps
	 * @param type    its type of conversation
	 * @return its venue: people get in and out as Authority keeps it, and closing deletes it
	 */
	public static @NotNull ConversationVenue kept(@NotNull GuildMessageChannel channel, @NotNull ConversationType type) {
		return new ConversationVenue(
				channel,
				type,
				user -> CompletableFuture.completedFuture(null),
				user -> CompletableFuture.completedFuture(null),
				() -> channel.delete().reason("The conversation closed").submit()
		);
	}

	/**
	 * @param limit a voice channel's member limit
	 * @return whether Discord takes it: 1 to 99, or 0 for none
	 */
	public static boolean validLimit(int limit) {
		return limit >= 0 && limit <= VoiceChannel.MAX_USERLIMIT;
	}
}
