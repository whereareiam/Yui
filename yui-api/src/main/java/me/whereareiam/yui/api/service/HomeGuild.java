package me.whereareiam.yui.api.service;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

/**
 * Yui's guild, the one {@code settings.yml} names: where its members, roles and channels are.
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
	 * @param guild a guild Yui is in
	 * @return whether it is Yui's guild
	 */
	boolean is(@NotNull Guild guild);
}
