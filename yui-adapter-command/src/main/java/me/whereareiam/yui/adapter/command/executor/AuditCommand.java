package me.whereareiam.yui.adapter.command.executor;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.message.CommandMessages;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.annotation.command.Optional;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.audit.AuditTrail;
import me.whereareiam.yui.api.model.fluctlight.Fluctlight;
import me.whereareiam.yui.api.persistence.AuditPersistence;
import me.whereareiam.yui.api.util.style.StyleKit;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.utils.TimeFormat;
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

	private final ObjectProvider<AuditTrail> trail;
	private final ObjectProvider<AuditPersistence> persistence;
	private final TextService texts;

	@Definition("audit")
	@Command("audit [entry]")
	public void onCommand(Interaction interaction, @Optional @Argument("entry") String entry) {
		Fluctlight fluctlight = interaction.fluctlight();
		EmbedBuilder embed = StyleKit.embeds().info().setTitle(texts.resolve(MESSAGES.title(), fluctlight));

		AuditPersistence kept = persistence.getIfAvailable();
		if (!trail.getObject().getStore().isEnabled() || kept == null) {
			reply(interaction, embed.setDescription(texts.resolve(MESSAGES.disabled(), fluctlight)));
			return;
		}

		String filter = entry == null || entry.isBlank() ? null : entry.trim().toLowerCase(Locale.ROOT);
		List<AuditPersistence.Record> records = kept.search(null, filter, SHOWN);
		reply(interaction, embed.setDescription(records.isEmpty()
				? texts.resolve(MESSAGES.empty(), fluctlight)
				: lines(records, fluctlight)));
	}

	private String lines(List<AuditPersistence.Record> records, Fluctlight fluctlight) {
		StringBuilder text = new StringBuilder();
		for (AuditPersistence.Record record : records) {
			String head = texts.resolve(MESSAGES.line(
					TimeFormat.RELATIVE.format(record.postedAt()),
					record.category().name().toLowerCase(Locale.ROOT),
					record.entry()
			), fluctlight);
			String line = head + "\n" + record.content();
			if (text.length() + line.length() + 2 > DESCRIPTION) break;

			text.append(line).append("\n\n");
		}

		return text.toString().trim();
	}

	private static void reply(Interaction interaction, EmbedBuilder embed) {
		interaction.replyCallback().replyEmbeds(embed.build()).setEphemeral(true).queue();
	}
}
