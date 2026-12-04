package me.whereareiam.yui.common.audit.type.user;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.type.audit.AuditCategory;
import me.whereareiam.yui.api.util.Audit;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class UserJoinAudit extends ListenerAdapter {
	private static final AuditMessages.Join MESSAGES = new GeneratedAuditMessages().member().join();

	private final TextService texts;

	@Override
	public void onGuildMemberJoin(@NonNull GuildMemberJoinEvent event) {
		Audit.log(AuditCategory.MEMBERS, Constants.AuditEntries.MEMBER_JOIN)
				.withLocalizedEmbed(locale -> {
					String title = texts.resolve(MESSAGES.title(), locale);
					String description = texts.resolve(MESSAGES.description(event.getUser().getAsMention()), locale);
					String targetField = texts.resolve(MESSAGES.fields().target(), locale);
					String accountCreatedField = texts.resolve(MESSAGES.fields().accountCreated(), locale);
					return new EmbedBuilder()
							.setTitle(title)
							.setDescription(description)
							.addField(targetField, event.getUser().getAsMention(), true)
							.addField(accountCreatedField, "<t:" + event.getUser().getTimeCreated().toEpochSecond() + ":R>", true)
							.setThumbnail(event.getUser().getEffectiveAvatarUrl())
							.setTimestamp(Instant.now())
							.build();
				})
				.send();
	}
}
