package me.whereareiam.yui.feeds.digest;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.entity.DigestEntryEntity;
import me.whereareiam.yui.feeds.message.DigestMessages;
import me.whereareiam.yui.feeds.message.GeneratedDigestMessages;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A digest's posts: the embed {@code feeds:digest} for each project, in the order they first appear, with the values
 * {@code {project}}, {@code {project.url}}, {@code {count}}, how many it gathered, and {@code {lines}}, a line for each
 * kind it gathered, how many and who.
 */
@Component
@RequiredArgsConstructor
public class DigestView {
	/**
	 * The most names a line shows.
	 */
	static final int NAMES = 5;

	/**
	 * The embed a digest is posted with.
	 */
	static final String EMBED = "feeds:digest";

	/**
	 * The values a digest's embed inserts.
	 */
	static final Set<String> VALUES = Set.of("project", "project.url", "count", "lines");

	private static final DigestMessages MESSAGES = new GeneratedDigestMessages();

	private final @NotNull Embeds embeds;

	/**
	 * @param entries what a route gathered, oldest first
	 * @return an embed for each project
	 */
	public @NotNull List<MessageEmbed> render(@NotNull List<DigestEntryEntity> entries) {
		Map<String, List<DigestEntryEntity>> projects = entries.stream()
				.collect(Collectors.groupingBy(DigestEntryEntity::getProjectName, LinkedHashMap::new, Collectors.toList()));

		List<MessageEmbed> rendered = new ArrayList<>();
		projects.values().forEach(project -> rendered.add(project(project)));

		return rendered;
	}

	/**
	 * @return what is wrong with a digest's embed; empty when nothing is
	 */
	public @NotNull List<String> faults() {
		return embeds.faults(Embed.of(EMBED), VALUES::contains).stream().map(fault -> "digest: " + fault).toList();
	}

	private MessageEmbed project(List<DigestEntryEntity> entries) {
		DigestEntryEntity first = entries.getFirst();
		Map<EventKind, List<DigestEntryEntity>> kinds = entries.stream()
				.collect(Collectors.groupingBy(DigestEntryEntity::getKind, () -> new EnumMap<>(EventKind.class), Collectors.toList()));

		List<Value> lines = new ArrayList<>();
		kinds.forEach((kind, gathered) -> {
			if (!lines.isEmpty()) lines.add(Value.text("\n"));
			lines.add(Value.nested(line(kind, gathered.size(), names(gathered))));
		});

		return embeds.of(EMBED, Map.of(
				"project", Value.text(first.getProjectName()),
				"project.url", Value.text(Objects.requireNonNullElse(first.getProjectUrl(), "")),
				"count", Value.number(entries.size()),
				"lines", Value.joined(lines)
		)).build();
	}

	private static Message line(EventKind kind, long count, Message names) {
		return switch (kind) {
			case FORK -> MESSAGES.forks(count, names);
			case WATCH -> MESSAGES.watchers(count, names);
			default -> MESSAGES.stars(count, names);
		};
	}

	private static Message names(List<DigestEntryEntity> gathered) {
		Set<String> names = new LinkedHashSet<>();
		gathered.stream().map(DigestEntryEntity::getSender).filter(Objects::nonNull).forEach(names::add);

		String shown = names.stream().limit(NAMES).collect(Collectors.joining(", "));
		if (names.size() <= NAMES) return MESSAGES.names(shown);

		return MESSAGES.moreNames(shown, names.size() - NAMES);
	}
}
