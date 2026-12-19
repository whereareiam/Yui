package me.whereareiam.yui.common.authority.layout;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * The audit entries of Authority, filed under {@code system}: {@code authority.channel-created},
 * {@code authority.channel-taken}, {@code authority.channel-deleted}, {@code authority.role-created},
 * {@code authority.role-taken}, {@code authority.role-deleted} and {@code authority.declined}.
 */
@Component
@RequiredArgsConstructor
public class AuthorityAudit {
	private static final AuditMessages.Authority MESSAGES = new GeneratedAuditMessages().authority();

	private final @NotNull TextService texts;
	private final @NotNull AuditService audit;
	private final @NotNull Embeds embeds;

	/**
	 * Yui made a channel for a key of the file.
	 */
	public void created(@NotNull GuildChannel channel, @NotNull String key) {
		audit.embed(AuditCategory.SYSTEM, Constants.AuditEntries.AUTHORITY_CHANNEL_CREATED, locale -> embeds.success()
				.setTitle(texts.resolve(MESSAGES.channelCreated().title(), locale))
				.setDescription(texts.resolve(MESSAGES.channelCreated().description(channel.getAsMention(), key), locale))
				.setTimestamp(Instant.now())
				.build());
	}

	/**
	 * Yui took over an existing channel for a key of the files.
	 */
	public void taken(@NotNull GuildChannel channel, @NotNull String key) {
		audit.embed(AuditCategory.SYSTEM, Constants.AuditEntries.AUTHORITY_CHANNEL_TAKEN, locale -> embeds.info()
				.setTitle(texts.resolve(MESSAGES.channelTaken().title(), locale))
				.setDescription(texts.resolve(MESSAGES.channelTaken().description(channel.getAsMention(), key), locale))
				.setTimestamp(Instant.now())
				.build());
	}

	/**
	 * Yui deleted a channel that left the file, as an operator confirmed.
	 */
	public void deleted(@NotNull String name, @NotNull String confirmer) {
		audit.embed(AuditCategory.SYSTEM, Constants.AuditEntries.AUTHORITY_CHANNEL_DELETED, locale -> embeds.warning()
				.setTitle(texts.resolve(MESSAGES.channelDeleted().title(), locale))
				.setDescription(texts.resolve(MESSAGES.channelDeleted().description(name, confirmer), locale))
				.setTimestamp(Instant.now())
				.build());
	}

	/**
	 * Yui made a role for a key of {@code roles/}.
	 */
	public void roleCreated(@NotNull Role role, @NotNull String key) {
		audit.embed(AuditCategory.SYSTEM, Constants.AuditEntries.AUTHORITY_ROLE_CREATED, locale -> embeds.success()
				.setTitle(texts.resolve(MESSAGES.roleCreated().title(), locale))
				.setDescription(texts.resolve(MESSAGES.roleCreated().description(role.getAsMention(), key), locale))
				.setTimestamp(Instant.now())
				.build());
	}

	/**
	 * Yui took over an existing role for a key of {@code roles/}.
	 */
	public void roleTaken(@NotNull Role role, @NotNull String key) {
		audit.embed(AuditCategory.SYSTEM, Constants.AuditEntries.AUTHORITY_ROLE_TAKEN, locale -> embeds.info()
				.setTitle(texts.resolve(MESSAGES.roleTaken().title(), locale))
				.setDescription(texts.resolve(MESSAGES.roleTaken().description(role.getAsMention(), key), locale))
				.setTimestamp(Instant.now())
				.build());
	}

	/**
	 * Yui deleted a role that left {@code roles/}, as an operator confirmed.
	 */
	public void roleDeleted(@NotNull String name, @NotNull String confirmer) {
		audit.embed(AuditCategory.SYSTEM, Constants.AuditEntries.AUTHORITY_ROLE_DELETED, locale -> embeds.warning()
				.setTitle(texts.resolve(MESSAGES.roleDeleted().title(), locale))
				.setDescription(texts.resolve(MESSAGES.roleDeleted().description(name, confirmer), locale))
				.setTimestamp(Instant.now())
				.build());
	}

	/**
	 * An operator declined a waiting change.
	 */
	public void declined(@NotNull String change, @NotNull String confirmer) {
		audit.embed(AuditCategory.SYSTEM, Constants.AuditEntries.AUTHORITY_DECLINED, locale -> embeds.info()
				.setTitle(texts.resolve(MESSAGES.declined().title(), locale))
				.setDescription(texts.resolve(MESSAGES.declined().description(confirmer, change), locale))
				.setTimestamp(Instant.now())
				.build());
	}
}
