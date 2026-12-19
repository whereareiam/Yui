package me.whereareiam.yui.common.audit.type.user;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import net.dv8tion.jda.api.audit.ActionType;
import net.dv8tion.jda.api.audit.AuditLogEntry;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.utils.MarkdownSanitizer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.stream.Collectors;

/**
 * Posts {@code member.leave} (category members) when a member leaves the guild. A member who was kicked in the last
 * seconds is left to {@link UserKickAudit}, which posts the kick instead.
 */
@Component
@RequiredArgsConstructor
public class UserLeaveAudit extends ListenerAdapter {
	private static final AuditMessages.Leave MESSAGES = new GeneratedAuditMessages().member().leave();

	private final @NotNull TextService texts;
	private final @NotNull AuditService audit;
	private final @NotNull Embeds embeds;

	@Override
	public void onGuildMemberRemove(GuildMemberRemoveEvent event) {
		// Check if this was a kick by querying audit logs
		event.getGuild().retrieveAuditLogs()
				.type(ActionType.KICK)
				.limit(1)
				.queue(entries -> {
					// Check if this was a kick
					if (!entries.isEmpty()) {
						AuditLogEntry entry = entries.getFirst();
						
						// If the kick was for this user and happened recently, skip logging as leave
						if (entry.getTargetIdLong() == event.getUser().getIdLong() &&
							entry.getTimeCreated().isAfter(OffsetDateTime.now().minusSeconds(5))) {
							return; // This is a kick, UserKickAudit will handle it
						}
					}

					// This is a normal leave
					audit.embed(AuditCategory.MEMBERS, Constants.AuditEntries.MEMBER_LEAVE, locale -> embed(event, locale));
				});
	}

	// The user's name and id stay readable once the mention shows a number, as it does for someone no longer here.
	private MessageEmbed embed(GuildMemberRemoveEvent event, DiscordLocale locale) {
		User user = event.getUser();
		String name = MarkdownSanitizer.escape(user.getName()) + " (" + user.getId() + ")";

		return embeds.warning()
				.setTitle(texts.resolve(MESSAGES.title(), locale))
				.setDescription(texts.resolve(MESSAGES.description(user.getAsMention()), locale))
				.addField(texts.resolve(MESSAGES.fields().target(), locale), user.getAsMention(), true)
				.addField(texts.resolve(MESSAGES.fields().user(), locale), name, true)
				.addField(texts.resolve(MESSAGES.fields().roles(), locale), roles(event.getMember(), locale), false)
				.setThumbnail(user.getEffectiveAvatarUrl())
				.setTimestamp(Instant.now())
				.build();
	}

	// The roles the member held as they left, as far as a field holds them.
	private String roles(@Nullable Member member, DiscordLocale locale) {
		String held = member == null ? "" : member.getRoles().stream().map(Role::getAsMention).collect(Collectors.joining(", "));
		if (held.isEmpty()) return texts.resolve(MESSAGES.fields().none(), locale);

		if (held.length() <= MessageEmbed.VALUE_MAX_LENGTH) return held;

		return held.substring(0, held.lastIndexOf(", ", MessageEmbed.VALUE_MAX_LENGTH - 3)) + ", …";
	}
}
