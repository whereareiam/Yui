package me.whereareiam.yui.api.service;

import me.whereareiam.yui.api.type.AuditCategory;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * An audit trail that records every entry, in English, and posts nothing: each as {@code <entry> <text>}, where the
 * text is a text entry's own or an embed's description.
 */
public final class RecordingAuditService implements AuditService {
	private final List<String> recorded = new ArrayList<>();

	@Override
	public @NotNull CompletableFuture<Void> audit(
			@NotNull AuditCategory category,
			@NotNull String entry,
			@NotNull MessageCreateData message
	) {
		String embedded = message.getEmbeds().stream().map(MessageEmbed::getDescription).findFirst().orElse("");

		return record(entry, message.getContent().isEmpty() ? embedded : message.getContent());
	}

	@Override
	public @NotNull CompletableFuture<Void> embed(
			@NotNull AuditCategory category,
			@NotNull String entry,
			@NotNull Function<DiscordLocale, MessageEmbed> embed
	) {
		return record(entry, embed.apply(DiscordLocale.ENGLISH_US).getDescription());
	}

	@Override
	public @NotNull CompletableFuture<Void> text(
			@NotNull AuditCategory category,
			@NotNull String entry,
			@NotNull Function<DiscordLocale, String> text
	) {
		return record(entry, text.apply(DiscordLocale.ENGLISH_US));
	}

	@Override
	public @NotNull Optional<String> channel(@NotNull AuditCategory category, @NotNull String entry) {
		return Optional.empty();
	}

	@Override
	public boolean isRecorded(@NotNull AuditCategory category, @NotNull String entry) {
		return true;
	}

	/**
	 * @return the entries recorded, in their order
	 */
	public @NotNull List<String> recorded() {
		return recorded;
	}

	private CompletableFuture<Void> record(String entry, String text) {
		recorded.add(entry + " " + text);

		return CompletableFuture.completedFuture(null);
	}
}
