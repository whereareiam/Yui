package me.whereareiam.yui.common.role;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The audit entry {@code member.role} of one change: the roles a member got and the roles they lost; in the success
 * colour when they only got roles, the warning one when they only lost them.
 */
@Component
@RequiredArgsConstructor
public class RoleChangeEntry {
	private static final AuditMessages.Role MESSAGES = new GeneratedAuditMessages().member().role();

	private final @NotNull TextService texts;
	private final @NotNull AuditService audit;
	private final @NotNull Embeds embeds;

	/**
	 * Posts the roles one change gave and took.
	 */
	void post(long member, @NotNull List<RoleChange> changes) {
		audit.embed(AuditCategory.MEMBERS, Constants.AuditEntries.MEMBER_ROLE, locale -> embed(member, changes, locale));
	}

	private MessageEmbed embed(long member, List<RoleChange> changes, DiscordLocale locale) {
		String mention = "<@" + member + ">";
		String given = lines(changes, true);
		String taken = lines(changes, false);

		EmbedBuilder embed = (taken.isEmpty() ? embeds.success() : given.isEmpty() ? embeds.warning() : embeds.info())
				.setTitle(texts.resolve(MESSAGES.title(), locale))
				.setDescription(texts.resolve(MESSAGES.description(mention), locale))
				.addField(texts.resolve(MESSAGES.fields().target(), locale), mention, false);
		if (!given.isEmpty()) embed.addField(texts.resolve(MESSAGES.fields().given(), locale), given, true);
		if (!taken.isEmpty()) embed.addField(texts.resolve(MESSAGES.fields().taken(), locale), taken, true);

		return embed.setTimestamp(Instant.now()).build();
	}

	// One line a role, its mention: the role says what it stands for, and the fact stays in the log and Discord's.
	private static String lines(List<RoleChange> changes, boolean given) {
		return changes.stream()
				.filter(change -> change.isGiven() == given)
				.map(change -> change.getRole().getAsMention())
				.collect(Collectors.joining("\n"));
	}
}
