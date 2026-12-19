package me.whereareiam.yui.feeds.digest;

import me.whereareiam.yui.feeds.FeedsTestbed;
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
	private final DigestView view = new DigestView(FeedsTestbed.TEXTS.getEmbeds());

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
		assertEquals("⭐ 7 new stars: member0, member1, member2, member3, member4 and 2 others", lines[0]);
		assertEquals("🍴 1 new fork: asuna", lines[1]);
		assertEquals("https://github.com/whereareiam/Yui", embeds.getFirst().getAuthor().getUrl());
	}

	private static DigestEntryEntity entry(String project, EventKind kind, String sender) {
		return new DigestEntryEntity(sender + kind + project, "stars", kind, project, "https://github.com/" + project, sender,
				Instant.parse("2026-12-13T10:00:00Z"));
	}
}
