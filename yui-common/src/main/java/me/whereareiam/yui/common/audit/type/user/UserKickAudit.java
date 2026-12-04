package me.whereareiam.yui.common.audit.type.user;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.type.audit.AuditCategory;
import me.whereareiam.yui.api.util.Audit;
import me.whereareiam.yui.api.util.style.StyleKit;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import net.dv8tion.jda.api.audit.ActionType;
import net.dv8tion.jda.api.audit.AuditLogEntry;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;

@Component
@RequiredArgsConstructor
public class UserKickAudit extends ListenerAdapter {
	private static final AuditMessages.Kick MESSAGES = new GeneratedAuditMessages().member().kick();

	private final TextService texts;

	@Override
	public void onGuildMemberRemove(GuildMemberRemoveEvent event) {
		event.getGuild()
				.retrieveAuditLogs()
				.type(ActionType.KICK)
				.limit(1)
				.queue(entries -> {
					if (entries.isEmpty()) return;

					AuditLogEntry entry = entries.getFirst();
					if (entry.getTargetIdLong() != event.getUser().getIdLong()) return;

					OffsetDateTime kickTime = entry.getTimeCreated();
					if (kickTime.isBefore(OffsetDateTime.now().minusSeconds(5))) return;

					User target = event.getUser();
					User moderator = entry.getUser();

					final String reason = entry.getReason() != null && !entry.getReason().isBlank()
							? entry.getReason()
							: "No reason provided";

					Audit.log(AuditCategory.MODERATION, Constants.AuditEntries.MEMBER_KICK)
							.withLocalizedEmbed(locale -> {
								String title = texts.resolve(MESSAGES.title(), locale);
								String description = texts.resolve(MESSAGES.description(target.getAsMention()), locale);
								String targetField = texts.resolve(MESSAGES.fields().target(), locale);
								String reasonField = texts.resolve(MESSAGES.fields().reason(), locale);
								String moderatorField = texts.resolve(MESSAGES.fields().moderator(), locale);

								return StyleKit.embeds().error()
										.setTitle(title)
										.setDescription(description)
										.addField(targetField, target.getAsMention(), true)
										.addField(moderatorField, moderator != null
												? moderator.getAsMention()
												: "Unknown", true
										).addField(reasonField, reason, false)
										.setThumbnail(target.getEffectiveAvatarUrl())
										.setTimestamp(Instant.now())
										.build();
							})
							.send();
				});
	}
}
