package me.whereareiam.yui.common.authority;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.common.authority.access.DefaultChannelAccess;
import me.whereareiam.yui.common.role.RoleKeeper;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.ISnowflake;
import net.dv8tion.jda.api.events.channel.ChannelDeleteEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleAddEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleRemoveEvent;
import net.dv8tion.jda.api.events.guild.override.GenericPermissionOverrideEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * What makes Authority check again: a member's fact changed, they joined, or their roles changed; a kept channel's
 * overwrites changed, perhaps by hand. A member who left loses the overwrites Yui
 * wrote for them, and a kept channel someone deleted is let go.
 */
@Component
@RequiredArgsConstructor
class AuthorityListener extends ListenerAdapter {
	private final @NotNull DefaultChannelAccess access;
	private final @NotNull HomeGuild home;
	private final @NotNull RoleKeeper roles;

	@TransactionalEventListener(fallbackExecution = true)
	public void onFactChanged(@NotNull FactChangedEvent event) {
		access.checkMember(event.getMember());
	}

	@Override
	public void onGuildMemberJoin(@NotNull GuildMemberJoinEvent event) {
		if (ours(event.getGuild())) access.checkMember(event.getUser().getIdLong());
	}

	@Override
	public void onGuildMemberRoleAdd(@NotNull GuildMemberRoleAddEvent event) {
		if (!ours(event.getGuild())) return;

		access.checkMember(event.getUser().getIdLong());
		roles.enforce(event.getUser().getIdLong(), event.getRoles().stream().map(ISnowflake::getIdLong).toList());
	}

	@Override
	public void onGuildMemberRoleRemove(@NotNull GuildMemberRoleRemoveEvent event) {
		if (!ours(event.getGuild())) return;

		access.checkMember(event.getUser().getIdLong());
		roles.enforce(event.getUser().getIdLong(), event.getRoles().stream().map(ISnowflake::getIdLong).toList());
	}

	@Override
	public void onGuildMemberRemove(@NotNull GuildMemberRemoveEvent event) {
		if (!ours(event.getGuild())) return;

		access.forgetMember(event.getUser().getIdLong());
	}

	@Override
	public void onGenericPermissionOverride(@NotNull GenericPermissionOverrideEvent event) {
		if (!ours(event.getGuild())) return;

		access.checkChannel(event.getChannel().getIdLong());
	}

	@Override
	public void onChannelDelete(@NotNull ChannelDeleteEvent event) {
		long channel = event.getChannel().getIdLong();
		if (access.keeps(channel)) access.forget(channel);
	}

	private boolean ours(Guild guild) {
		return home.is(guild);
	}
}
