package me.whereareiam.yui.common.listener.guild;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.common.role.RoleKeeper;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Gives a member who joins the roles whose {@code when} they pass, so a member who rejoins gets back the roles of the
 * languages they speak and of every plugin's facts.
 */
@Component
@RequiredArgsConstructor
public class GuildMemberJoinListener extends ListenerAdapter {
	private final @NotNull RoleKeeper roles;

	@Override
	public void onGuildMemberJoin(@NotNull GuildMemberJoinEvent event) {
		roles.restore(event.getUser().getIdLong());
	}
}
