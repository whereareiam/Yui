package me.whereareiam.yui.common.listener.guild;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.common.fluctlight.FluctlightCache;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Forgets the cached fluctlight of a member who leaves the guild, so a member who comes back is read fresh from the
 * database.
 */
@Component
@RequiredArgsConstructor
public class GuildMemberRemoveListener extends ListenerAdapter {
	private final @NotNull FluctlightCache fluctlightCache;

	@Override
	public void onGuildMemberRemove(GuildMemberRemoveEvent event) {
		fluctlightCache.invalidate(event.getUser().getIdLong());
	}
}
