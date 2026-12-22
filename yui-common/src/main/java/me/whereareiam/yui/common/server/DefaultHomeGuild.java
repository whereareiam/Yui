package me.whereareiam.yui.common.server;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.installation.api.model.Server;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/**
 * The guild of the server this context of Yui serves, through JDA.
 */
@Service
@RequiredArgsConstructor
public class DefaultHomeGuild implements HomeGuild {
	private final @NotNull JDA jda;
	private final @NotNull Server server;

	@Override
	public @Nullable Guild guild() {
		return jda.getGuildById(server.getId());
	}

	@Override
	public @NotNull CompletableFuture<Member> member(long id) {
		Guild guild = guild();
		if (guild == null) return CompletableFuture.failedFuture(new IllegalStateException("Yui is not in its guild"));

		return guild.retrieveMemberById(id).submit();
	}

	@Override
	public boolean is(@NotNull Guild guild) {
		return guild.getIdLong() == server.getId();
	}
}
