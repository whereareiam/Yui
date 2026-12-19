package me.whereareiam.yui.adapter.command.executor.server;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.server.AtlasMessages;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.annotation.command.Optional;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.Guild;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * {@code /yui atlas [kind]}: the names of Atlas of a kind, each with what Discord calls what it stands for now, so a
 * renamed or deleted role shows; without a kind, how many names each kind has.
 */
@Component
@RequiredArgsConstructor
public class AtlasCommand {
	private static final int DESCRIPTION = 4000;
	private static final AtlasMessages MESSAGES = new GeneratedCommandMessages().atlas();

	private final @NotNull Atlas atlas;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull Replies replies;

	@Definition("atlas")
	@Command("atlas [kind]")
	public void onCommand(@NotNull Interaction interaction, @Optional @Argument("kind") @Nullable String asked) {
		Fluctlight user = interaction.getFluctlight();
		if (asked == null || asked.isBlank()) {
			replies.show(interaction.getReplyCallback(), embeds.info()
					.setTitle(texts.resolve(MESSAGES.title("*"), user))
					.setDescription(overview())
					.build());
			return;
		}

		java.util.Optional<AtlasKind> found = atlas.kind(asked.trim());
		if (found.isEmpty()) {
			String known = atlas.kinds().stream().map(AtlasKind::plural).collect(Collectors.joining(", "));
			replies.warning(interaction.getReplyCallback(), MESSAGES.unknown(asked.trim(), known));
			return;
		}

		Map<String, Set<Long>> names = atlas.names(found.get());
		String lines = names.isEmpty() ? texts.resolve(MESSAGES.empty(), user) : lines(found.get(), names, interaction.getGuild(), user);
		replies.show(interaction.getReplyCallback(), embeds.info()
				.setTitle(texts.resolve(MESSAGES.title(found.get().plural()), user))
				.setDescription(lines)
				.build());
	}

	private String overview() {
		return atlas.kinds().stream()
				.map(kind -> "`" + kind.plural() + "` · " + atlas.names(kind).size())
				.collect(Collectors.joining("\n"));
	}

	private String lines(AtlasKind kind, Map<String, Set<Long>> names, @Nullable Guild guild, Fluctlight user) {
		StringBuilder text = new StringBuilder();
		for (Map.Entry<String, Set<Long>> name : names.entrySet()) {
			String things = name.getValue().stream()
					.map(id -> describe(kind, guild, id, user))
					.collect(Collectors.joining(", "));
			String line = texts.resolve(MESSAGES.line(name.getKey(), things), user);
			if (text.length() + line.length() + 1 > DESCRIPTION) break;

			text.append(line).append('\n');
		}

		return text.toString().trim();
	}

	private String describe(AtlasKind kind, @Nullable Guild guild, long id, Fluctlight user) {
		if (guild == null) return String.valueOf(id);

		return kind.describe(guild, id).orElseGet(() -> texts.resolve(MESSAGES.missing(String.valueOf(id)), user));
	}
}
