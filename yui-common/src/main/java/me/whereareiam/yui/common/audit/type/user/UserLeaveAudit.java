package me.whereareiam.yui.common.audit.type.user;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.audit.ActionType;
import net.dv8tion.jda.api.audit.AuditLogEntry;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;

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
					audit.embed(AuditCategory.MEMBERS, Constants.AuditEntries.MEMBER_LEAVE, locale -> {
						String title = texts.resolve(MESSAGES.title(), locale);
						String description = texts.resolve(MESSAGES.description(event.getUser().getAsMention()), locale);
						String targetField = texts.resolve(MESSAGES.fields().target(), locale);

						return new EmbedBuilder()
								.setTitle(title)
								.setDescription(description)
								.addField(targetField, event.getUser().getAsMention(), true)
								.setThumbnail(event.getUser().getEffectiveAvatarUrl())
								.setTimestamp(Instant.now())
								.build();
					});
				});
	}
}
