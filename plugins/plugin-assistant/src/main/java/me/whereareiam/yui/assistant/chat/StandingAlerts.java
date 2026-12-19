package me.whereareiam.yui.assistant.chat;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.parley.feature.standing.model.Stance;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.assistant.message.AssistantMessages;
import me.whereareiam.yui.assistant.message.AuditMessages;
import me.whereareiam.yui.assistant.message.GeneratedAssistantMessages;
import me.whereareiam.yui.assistant.message.GeneratedAuditMessages;
import me.whereareiam.yui.assistant.model.config.agent.standing.AlertEntry;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * An agent's call for help when a member's standing with it falls into its alert band: in the channel the member wrote
 * in, in the server's language, it calls one online member of the alert's roles, mentioning only them, or all the
 * roles when nobody is online; and the audit trail records it as {@code assistant.standing}, in the
 * moderation category.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StandingAlerts {
	private static final AssistantMessages MESSAGES = new GeneratedAssistantMessages();
	private static final AuditMessages AUDIT = new GeneratedAuditMessages();

	private final @NotNull StaffPick pick;
	private final @NotNull Atlas atlas;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull AuditService audit;

	/**
	 * @param agent   the agent's name
	 * @param alert   its alert
	 * @param message the message after which the member's standing fell into the band
	 * @param stance  the member's standing now
	 */
	public void fell(@NotNull String agent, @NotNull AlertEntry alert, @NotNull Message message, @NotNull Stance stance) {
		long offender = message.getAuthor().getIdLong();
		List<Long> roles = alert.getRoles().stream().flatMap(role -> atlas.ids(role).stream()).distinct().toList();
		log.info("[Assistant] {} calls for help: {} fell to {} with {} points", agent, offender, stance.getBand(), stance.getPoints());

		pick.pick(agent, message.getGuild(), roles, offender).ifPresentOrElse(
				member -> message.getChannel()
						.sendMessage(texts.resolve(MESSAGES.bullied(member.getAsMention(), "<@" + offender + ">")))
						.setAllowedMentions(List.of())
						.mentionUsers(member.getIdLong())
						.queue(),
				() -> message.getChannel()
						.sendMessage(texts.resolve(MESSAGES.bulliedNobodyOnline(mentions(roles), "<@" + offender + ">")))
						.setAllowedMentions(List.of())
						.mentionRoles(roles.stream().map(String::valueOf).toList())
						.queue());

		audit.embed(AuditCategory.MODERATION, "assistant.standing", locale -> embeds.warning()
				.setTitle(texts.resolve(AUDIT.standing().title(agent, stance.getBand()), locale))
				.setDescription(texts.resolve(AUDIT.standing().description("<@" + offender + ">", stance.getPoints(),
						message.getChannel().getAsMention(), message.getJumpUrl()), locale))
				.build());
	}

	private static String mentions(List<Long> roles) {
		return roles.stream().map(role -> "<@&" + role + ">").collect(Collectors.joining(" "));
	}
}
