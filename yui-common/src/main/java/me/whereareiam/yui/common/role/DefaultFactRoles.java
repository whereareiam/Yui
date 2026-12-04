package me.whereareiam.yui.common.role;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.service.FactRoles;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.UserSnowflake;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

/**
 * Changes roles in Yui's guild for facts, logs each change and posts it as {@code member.role} (category members).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultFactRoles implements FactRoles {
	private static final AuditMessages.Role MESSAGES = new GeneratedAuditMessages().member().role();

	private final @NotNull JDA jda;
	private final @NotNull ObjectProvider<Settings> settings;
	private final @NotNull TextService texts;
	private final @NotNull AuditService audit;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull CompletableFuture<Void> hold(long member, @NotNull String role, boolean holds, @NotNull String fact) {
		Guild guild = jda.getGuildById(settings.getObject().getGuild());
		Role found = guild == null ? null : guild.getRoleById(role);
		if (found == null) {
			log.warn("[Roles] No role {} in Yui's guild to {} for {}", role, holds ? "give" : "take", fact);
			return CompletableFuture.completedFuture(null);
		}

		UserSnowflake user = UserSnowflake.fromId(member);
		var change = holds ? guild.addRoleToMember(user, found) : guild.removeRoleFromMember(user, found);

		return change.reason(fact).submit()
				.thenAccept(done -> logged(member, found, holds, fact))
				.exceptionally(error -> {
					String verb = holds ? "give" : "take";
					log.warn("[Roles] Could not {} {} {} for {}: {}", verb, member, found.getName(), fact, error.getMessage());
					return null;
				});
	}

	private void logged(long member, Role role, boolean holds, String fact) {
		log.info("[Roles] {} {} {} for {}", holds ? "Gave" : "Took", member, role.getName(), fact);
		audit.embed(AuditCategory.MEMBERS, Constants.AuditEntries.MEMBER_ROLE, locale -> embed(member, role, holds, fact, locale));
	}

	// The entry as the other entries of members are: a title, what happened, and who, which role and why.
	private MessageEmbed embed(long member, Role role, boolean holds, String fact, DiscordLocale locale) {
		String mention = "<@" + member + ">";
		Message title = holds ? MESSAGES.given().title() : MESSAGES.taken().title();
		Message description = holds
				? MESSAGES.given().description(mention, role.getAsMention())
				: MESSAGES.taken().description(mention, role.getAsMention());

		return (holds ? embeds.success() : embeds.warning())
				.setTitle(texts.resolve(title, locale))
				.setDescription(texts.resolve(description, locale))
				.addField(texts.resolve(MESSAGES.fields().target(), locale), mention, true)
				.addField(texts.resolve(MESSAGES.fields().role(), locale), role.getAsMention(), true)
				.addField(texts.resolve(MESSAGES.fields().reason(), locale), fact, false)
				.setTimestamp(Instant.now())
				.build();
	}
}
