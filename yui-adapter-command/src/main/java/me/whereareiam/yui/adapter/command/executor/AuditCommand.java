package me.whereareiam.yui.adapter.command.executor;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.message.CommandMessages;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.annotation.command.Optional;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.audit.AuditTrail;
import me.whereareiam.yui.api.persistence.core.AuditPersistence;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.utils.TimeFormat;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * {@code /audit [entry]}: the newest kept entries of the audit trail, those whose name contains {@code entry} if
 * given. Needs {@code audit.yml}'s {@code store}.
 */
@Component
@RequiredArgsConstructor
public class AuditCommand {
	private static final int SHOWN = 10;
	private static final int DESCRIPTION = 4000;
	private static final CommandMessages.Audit MESSAGES = new GeneratedCommandMessages().audit();

	private final @NotNull ObjectProvider<AuditTrail> trail;
	private final @NotNull ObjectProvider<AuditPersistence> persistence;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull Replies replies;

	@Definition("audit")
	@Command("audit [entry]")
	public void onCommand(@NotNull Interaction interaction, @Optional @Argument("entry") @Nullable String entry) {
		Fluctlight fluctlight = interaction.getFluctlight();
		EmbedBuilder embed = embeds.info().setTitle(texts.resolve(MESSAGES.title(), fluctlight));

		AuditPersistence kept = persistence.getIfAvailable();
		if (!trail.getObject().getStore().isEnabled() || kept == null) {
			replies.show(interaction.getReplyCallback(), embed.setDescription(texts.resolve(MESSAGES.disabled(), fluctlight)).build());
			return;
		}

		String filter = entry == null || entry.isBlank() ? null : entry.trim().toLowerCase(Locale.ROOT);
		List<AuditPersistence.Record> records = kept.search(null, filter, SHOWN);
		String lines = records.isEmpty() ? texts.resolve(MESSAGES.empty(), fluctlight) : lines(records, fluctlight);
		replies.show(interaction.getReplyCallback(), embed.setDescription(lines).build());
	}

	private String lines(List<AuditPersistence.Record> records, Fluctlight fluctlight) {
		StringBuilder text = new StringBuilder();
		for (AuditPersistence.Record record : records) {
			String head = texts.resolve(MESSAGES.line(
					TimeFormat.RELATIVE.format(record.getPostedAt()),
					record.getCategory(),
					record.getEntry()
			), fluctlight);
			String line = head + "\n" + record.getContent();
			if (text.length() + line.length() + 2 > DESCRIPTION) break;

			text.append(line).append("\n\n");
		}

		return text.toString().trim();
	}
}
