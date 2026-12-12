package me.whereareiam.yui.common.authority;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.common.authority.access.DefaultChannelAccess;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.channel.ChannelDeleteEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleAddEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleRemoveEvent;
import net.dv8tion.jda.api.events.guild.override.GenericPermissionOverrideEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * What makes Authority check again: a member's fact changed, they joined, or their roles changed; a kept channel's
 * overwrites of a member or of {@code @everyone} changed, perhaps by hand. A member who left loses the overwrites Yui
 * wrote for them, and a kept channel someone deleted is let go.
 */
@Component
@RequiredArgsConstructor
class AuthorityListener extends ListenerAdapter {
	private final @NotNull DefaultChannelAccess access;
	private final @NotNull ObjectProvider<Settings> settings;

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
		if (ours(event.getGuild())) access.checkMember(event.getUser().getIdLong());
	}

	@Override
	public void onGuildMemberRoleRemove(@NotNull GuildMemberRoleRemoveEvent event) {
		if (ours(event.getGuild())) access.checkMember(event.getUser().getIdLong());
	}

	@Override
	public void onGuildMemberRemove(@NotNull GuildMemberRemoveEvent event) {
		if (!ours(event.getGuild())) return;

		access.forgetMember(event.getUser().getIdLong());
	}

	@Override
	public void onGenericPermissionOverride(@NotNull GenericPermissionOverrideEvent event) {
		if (!ours(event.getGuild())) return;
		if (event.isRoleOverride() && !event.getGuild().getPublicRole().equals(event.getRole())) return;

		access.checkChannel(event.getChannel().getIdLong());
	}

	@Override
	public void onChannelDelete(@NotNull ChannelDeleteEvent event) {
		long channel = event.getChannel().getIdLong();
		if (access.keeps(channel)) access.forget(channel);
	}

	private boolean ours(Guild guild) {
		return guild.getId().equals(settings.getObject().getGuild());
	}
}
