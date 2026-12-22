package me.whereareiam.yui.api.service;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

/**
 * The guild of the server a context of Yui serves: where its members, roles and channels are. Yui may be in others too,
 * so a channel is looked up here and not in all of Discord, where an id could name one of another server.
 *
 * <pre>{@code
 * Guild guild = home.guild();
 * if (guild == null) return;
 *
 * home.member(userId).thenAccept(member -> guild.addRoleToMember(member, role).queue());
 * }</pre>
 */
public interface HomeGuild {
	/**
	 * @return the guild, or {@code null} while Discord does not give it to Yui, such as when Yui is not in it
	 */
	@Nullable Guild guild();

	/**
	 * Retrieves a member of the guild from Discord.
	 *
	 * @param id the member's user id
	 * @return completes with the member; fails when the guild is not there or the user is not in it
	 */
	@NotNull CompletableFuture<Member> member(long id);

	/**
	 * @param type the kind of channel
	 * @param id   its id
	 * @param <T>  the kind of channel
	 * @return the guild's channel or thread of that id, or {@code null} when the guild has none of that kind
	 */
	default <T extends GuildChannel> @Nullable T channel(@NotNull Class<T> type, long id) {
		Guild guild = guild();

		return guild == null ? null : guild.getChannelById(type, id);
	}

	/**
	 * @param guild a guild Yui is in
	 * @return whether it is Yui's guild
	 */
	boolean is(@NotNull Guild guild);
}
