package me.whereareiam.yui.common.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.service.HomeGuild;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/**
 * Yui's guild through JDA, by the id {@code settings.yml} names as it stands at each call.
 */
@Service
@RequiredArgsConstructor
public class DefaultHomeGuild implements HomeGuild {
	private final @NotNull JDA jda;
	private final @NotNull ObjectProvider<Settings> settings;

	@Override
	public @Nullable Guild guild() {
		String id = settings.getObject().getGuild();

		return id == null ? null : jda.getGuildById(id);
	}

	@Override
	public @NotNull CompletableFuture<Member> member(long id) {
		Guild guild = guild();
		if (guild == null) return CompletableFuture.failedFuture(new IllegalStateException("Yui is not in its guild"));

		return guild.retrieveMemberById(id).submit();
	}

	@Override
	public boolean is(@NotNull Guild guild) {
		return guild.getId().equals(settings.getObject().getGuild());
	}
}
