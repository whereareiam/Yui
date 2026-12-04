package me.whereareiam.yui.gradle.texts;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MessageArgumentsTest {
	@Test
	void plainValues_AreTheirNames() {
		assertEquals(Set.of("mention", "name"), MessageArguments.of("{mention} met {name}"));
	}

	@Test
	void theWordsOfABranch_AreTextAndItsValuesAreRead() {
		String line = "**{posted}** · {category, select, MEMBERS {Mitglieder} other {{category}}} · `{entry}`";

		assertEquals(Set.of("category", "entry", "posted"), MessageArguments.of(line));
	}

	@Test
	void aPluralsBranches_InsertTheirOwnValues() {
		assertEquals(Set.of("count", "who"), MessageArguments.of("{count, plural, one {# минуту {who}} few {# минуты} other {# минут}}"));
	}

	@Test
	void anApostropheBeforeABrace_QuotesItAndAnyOtherIsText() {
		assertEquals(Set.of("name"), MessageArguments.of("don't write '{this}' for {name}"));
	}
}
