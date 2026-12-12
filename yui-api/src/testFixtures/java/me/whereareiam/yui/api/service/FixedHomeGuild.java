package me.whereareiam.yui.api.service;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

/**
 * Yui's guild in a test: the guild the test gives, or none, with its members retrieved through it.
 */
public final class FixedHomeGuild implements HomeGuild {
	private final @Nullable Guild guild;

	/**
	 * @param guild the guild, a mock or {@code null} for Yui not being in its guild
	 */
	public FixedHomeGuild(@Nullable Guild guild) {
		this.guild = guild;
	}

	@Override
	public @Nullable Guild guild() {
		return guild;
	}

	@Override
	public @NotNull CompletableFuture<Member> member(long id) {
		if (guild == null) return CompletableFuture.failedFuture(new IllegalStateException("No guild"));

		return guild.retrieveMemberById(id).submit();
	}

	@Override
	public boolean is(@NotNull Guild other) {
		return other == guild;
	}
}
