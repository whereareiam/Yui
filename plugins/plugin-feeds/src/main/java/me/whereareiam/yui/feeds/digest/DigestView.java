package me.whereareiam.yui.feeds.digest;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.entity.DigestEntryEntity;
import me.whereareiam.yui.feeds.message.DigestMessages;
import me.whereareiam.yui.feeds.message.GeneratedDigestMessages;
import me.whereareiam.yui.feeds.model.PostColors;
import me.whereareiam.yui.feeds.post.PostEmbeds;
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
 * A digest's posts: an embed for each project, in the order they first appear, headed by the project and with a line
 * for each kind it gathered, how many and who.
 */
@Component
@RequiredArgsConstructor
public class DigestView {
	/**
	 * The most names a line shows.
	 */
	static final int NAMES = 5;

	private static final DigestMessages MESSAGES = new GeneratedDigestMessages();

	private final @NotNull TextService texts;
	private final @NotNull PostEmbeds embeds;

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

	private MessageEmbed project(List<DigestEntryEntity> entries) {
		DigestEntryEntity first = entries.getFirst();
		Map<EventKind, List<DigestEntryEntity>> kinds = entries.stream()
				.collect(Collectors.groupingBy(DigestEntryEntity::getKind, () -> new EnumMap<>(EventKind.class), Collectors.toList()));

		List<String> lines = new ArrayList<>();
		kinds.forEach((kind, gathered) -> lines.add(texts.resolve(line(kind, gathered.size(), names(gathered)))));

		return embeds.start(PostColors::getDigest)
				.setAuthor(first.getProjectName(), first.getProjectUrl())
				.setDescription(String.join("\n", lines))
				.build();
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
