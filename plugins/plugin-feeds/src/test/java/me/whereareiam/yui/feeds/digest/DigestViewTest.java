package me.whereareiam.yui.feeds.digest;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.entity.DigestEntryEntity;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Sums up a route's gathered entries, an embed for each project and a line for each kind.
 */
class DigestViewTest {
	private final DigestView view = new DigestView(new KeyTextService(), new PlainEmbeds());

	@Test
	void eachProject_HasALineForEachKind_WithTheFirstFewNames() {
		List<DigestEntryEntity> entries = new ArrayList<>();
		for (int star = 0; star < 7; star++) entries.add(entry("whereareiam/Yui", EventKind.STAR, "member" + star));
		entries.add(entry("whereareiam/Yui", EventKind.FORK, "asuna"));
		entries.add(entry("whereareiam/Parley", EventKind.STAR, "kirito"));

		List<MessageEmbed> embeds = view.render(entries);

		assertEquals(2, embeds.size());
		assertEquals("whereareiam/Yui", Objects.requireNonNull(embeds.getFirst().getAuthor()).getName());
		String[] lines = Objects.requireNonNull(embeds.getFirst().getDescription()).split("\n");
		assertEquals(2, lines.length);
		assertEquals("feeds.digests.stars 7 feeds.digests.more-names", lines[0]);
		assertEquals("feeds.digests.forks 1 feeds.digests.names", lines[1]);
	}

	private static DigestEntryEntity entry(String project, EventKind kind, String sender) {
		return new DigestEntryEntity(sender + kind + project, "stars", kind, project, "https://github.com/" + project, sender,
				Instant.parse("2026-12-13T10:00:00Z"));
	}
}
