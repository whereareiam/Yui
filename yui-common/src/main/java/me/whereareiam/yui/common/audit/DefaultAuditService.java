package me.whereareiam.yui.common.audit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.audit.model.config.AuditTrail;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.persistence.core.AuditPersistence;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.type.AuditCategory;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

import java.time.Clock;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Posts audit entries to the channel {@code audit.yml} gives their category, or the category the file sends the
 * entry to, and keeps them in the database when {@code store} is on. A channel that cannot be found or written to is
 * logged; the entry is then not posted. Neither is one whose channel is declared in {@code channels/} and not made yet,
 * such as the entry of a role or channel Yui makes before it. An entry the database fails to keep is logged and still
 * posted. An entry built for its locale is built in Yui's default one.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultAuditService implements AuditService {
	private final @NotNull ObjectProvider<AuditTrail> trail;
	private final @NotNull ObjectProvider<AuditPersistence> persistence;
	private final @NotNull ObjectProvider<Settings> settings;
	private final @NotNull HomeGuild home;
	private final @NotNull Clock clock;
	private final @NotNull Atlas atlas;

	@Override
	public @NotNull CompletableFuture<Void> audit(
			@NotNull AuditCategory category,
			@NotNull String entry,
			@NotNull MessageCreateData message
	) {
		if (trail.getObject().stores(entry)) keep(category, entry, message);

		Optional<String> channelId = channel(category, entry);
		if (channelId.isEmpty()) return CompletableFuture.completedFuture(null);

		TextChannel channel = home.channel(TextChannel.class, Long.parseUnsignedLong(channelId.get()));
		if (channel == null) {
			log.warn("[Audit] Channel {} of {} entries is not found, {} is not posted", channelId.get(), category, entry);
			return CompletableFuture.completedFuture(null);
		}

		return channel.sendMessage(message)
				.submit()
				.thenApply(ignored -> (Void) null)
				.exceptionally(error -> {
					log.error("[Audit] Could not post {} to channel {}", entry, channelId.get(), error);
					return null;
				});
	}

	@Override
	public @NotNull CompletableFuture<Void> embed(
			@NotNull AuditCategory category,
			@NotNull String entry,
			@NotNull Function<DiscordLocale, MessageEmbed> embed
	) {
		if (!isRecorded(category, entry)) return CompletableFuture.completedFuture(null);

		return audit(category, entry, MessageCreateData.fromEmbeds(embed.apply(settings.getObject().getLocale())));
	}

	@Override
	public @NotNull CompletableFuture<Void> text(
			@NotNull AuditCategory category,
			@NotNull String entry,
			@NotNull Function<DiscordLocale, String> text
	) {
		if (!isRecorded(category, entry)) return CompletableFuture.completedFuture(null);

		return audit(category, entry, MessageCreateData.fromContent(text.apply(settings.getObject().getLocale())));
	}

	@Override
	public boolean isRecorded(@NotNull AuditCategory category, @NotNull String entry) {
		return isPosted(category, entry) || trail.getObject().stores(entry);
	}

	private void keep(AuditCategory category, String entry, MessageCreateData message) {
		AuditPersistence store = persistence.getIfAvailable();
		if (store == null) return;

		try {
			store.save(new AuditPersistence.Record(category, entry, clock.instant(), AuditText.of(message)));
		} catch (DataAccessException | TransactionException exception) {
			log.error("[Audit] Could not keep {}", entry, exception);
		}
	}

	@Override
	public @NotNull Optional<String> channel(@NotNull AuditCategory category, @NotNull String entry) {
		return trail.getObject().channel(category, entry)
				.filter(channel -> !atlas.ids(channel).isEmpty())
				.map(channel -> String.valueOf(atlas.id(channel)));
	}
}
