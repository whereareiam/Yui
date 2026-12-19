package me.whereareiam.yui.common.audit.type.user;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Posts {@code member.join} (category members) when a member joins the guild, with their mention and how old their
 * account is.
 */
@Component
@RequiredArgsConstructor
public class UserJoinAudit extends ListenerAdapter {
	private static final AuditMessages.Join MESSAGES = new GeneratedAuditMessages().member().join();

	private final @NotNull TextService texts;
	private final @NotNull AuditService audit;
	private final @NotNull Embeds embeds;

	@Override
	public void onGuildMemberJoin(@NonNull GuildMemberJoinEvent event) {
		audit.embed(AuditCategory.MEMBERS, Constants.AuditEntries.MEMBER_JOIN, locale -> {
			String title = texts.resolve(MESSAGES.title(), locale);
			String description = texts.resolve(MESSAGES.description(event.getUser().getAsMention()), locale);
			String targetField = texts.resolve(MESSAGES.fields().target(), locale);
			String accountCreatedField = texts.resolve(MESSAGES.fields().accountCreated(), locale);
			return embeds.info()
					.setTitle(title)
					.setDescription(description)
					.addField(targetField, event.getUser().getAsMention(), true)
					.addField(accountCreatedField, "<t:" + event.getUser().getTimeCreated().toEpochSecond() + ":R>", true)
					.setThumbnail(event.getUser().getEffectiveAvatarUrl())
					.setTimestamp(Instant.now())
					.build();
		});
	}
}
