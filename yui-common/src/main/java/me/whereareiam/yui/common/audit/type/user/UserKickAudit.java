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
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;

/**
 * Posts {@code member.kick} (category moderation) when a member who leaves the guild was kicked: the newest entry
 * of the guild's audit log is a kick of that member from the last seconds. It names the moderator and the reason the
 * log gives.
 */
@Component
@RequiredArgsConstructor
public class UserKickAudit extends ListenerAdapter {
	private static final AuditMessages.Kick MESSAGES = new GeneratedAuditMessages().member().kick();

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull AuditService audit;

	@Override
	public void onGuildMemberRemove(GuildMemberRemoveEvent event) {
		User target = event.getUser();

		event.getGuild()
				.retrieveAuditLogs()
				.type(ActionType.KICK)
				.limit(1)
				.queue(entries -> entries.stream()
						.findFirst()
						.filter(entry -> kicked(entry, target))
						.ifPresent(entry -> post(target, entry)));
	}

	private static boolean kicked(AuditLogEntry entry, User target) {
		if (entry.getTargetIdLong() != target.getIdLong()) return false;

		return !entry.getTimeCreated().isBefore(OffsetDateTime.now().minusSeconds(5));
	}

	private void post(User target, AuditLogEntry entry) {
		User moderator = entry.getUser();
		String reason = entry.getReason() != null && !entry.getReason().isBlank()
				? entry.getReason()
				: "No reason provided";

		audit.embed(AuditCategory.MODERATION, Constants.AuditEntries.MEMBER_KICK, locale -> embed(target, moderator, reason, locale));
	}

	private MessageEmbed embed(User target, @Nullable User moderator, String reason, DiscordLocale locale) {
		String title = texts.resolve(MESSAGES.title(), locale);
		String description = texts.resolve(MESSAGES.description(target.getAsMention()), locale);
		String targetField = texts.resolve(MESSAGES.fields().target(), locale);
		String reasonField = texts.resolve(MESSAGES.fields().reason(), locale);
		String moderatorField = texts.resolve(MESSAGES.fields().moderator(), locale);

		return embeds.error()
				.setTitle(title)
				.setDescription(description)
				.addField(targetField, target.getAsMention(), true)
				.addField(moderatorField, moderator != null ? moderator.getAsMention() : "Unknown", true)
				.addField(reasonField, reason, false)
				.setThumbnail(target.getEffectiveAvatarUrl())
				.setTimestamp(Instant.now())
				.build();
	}
}
