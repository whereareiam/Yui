package me.whereareiam.yui.common.role;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.role.FactRoles;
import me.whereareiam.yui.api.type.audit.AuditCategory;
import me.whereareiam.yui.api.util.Audit;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.UserSnowflake;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/**
 * Changes roles in Yui's guild for facts, logs each change and posts it as {@code member.role} (category members).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultFactRoles implements FactRoles {
	private static final AuditMessages.Role MESSAGES = new GeneratedAuditMessages().member().role();

	private final JDA jda;
	private final ObjectProvider<Settings> settings;
	private final TextService texts;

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
					log.warn("[Roles] Could not {} {} {} for {}: {}", holds ? "give" : "take", member, found.getName(), fact, error.getMessage());
					return null;
				});
	}

	private void logged(long member, Role role, boolean holds, String fact) {
		log.info("[Roles] {} {} {} for {}", holds ? "Gave" : "Took", member, role.getName(), fact);
		String mention = "<@" + member + ">";
		Message change = holds
				? MESSAGES.given(mention, role.getAsMention(), fact)
				: MESSAGES.taken(mention, role.getAsMention(), fact);

		Audit.log(AuditCategory.MEMBERS, Constants.AuditEntries.MEMBER_ROLE)
				.withLocalizedText(locale -> texts.resolve(change, locale))
				.send();
	}
}
