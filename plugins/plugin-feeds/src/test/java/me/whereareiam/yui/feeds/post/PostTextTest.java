package me.whereareiam.yui.feeds.post;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Shortens texts and makes plain excerpts of what subjects say.
 */
class PostTextTest {
	@Test
	void anIssueForm_BecomesItsFieldsAsPairs_WithoutItsImagesAndUnansweredFields() {
		String form = """
				### Theme version

				1.8.0

				### Forgejo version

				17.0.1

				### Screenshots

				<img width="802" alt="Summary" src="https://github.com/user-attachments/assets/1" />

				### Anything else

				_No response_

				### Steps

				1. Open **Actions**
				2. See the [summary](https://example.org)
				""";

		assertEquals("Theme version: 1.8.0 · Forgejo version: 17.0.1 · Steps: 1. Open Actions 2. See the summary",
				PostText.excerpt(form, 200));
	}

	@Test
	void plainWords_LoseTheirBlankLinesHtmlAndImages_ButKeepTheirLines() {
		String body = "<!-- template -->\nThe list overflows.\n\n\n![shot](https://i/1.png)\n<p>It &amp; the page <b>scroll</b>.</p>";

		assertEquals("The list overflows.\nIt & the page scroll.", PostText.excerpt(body, 200));
	}

	@Test
	void aLongExcerpt_IsCutAtAWord() {
		String excerpt = PostText.excerpt("word ".repeat(100), 200);

		assertTrue(excerpt.length() <= 200, excerpt);
		assertTrue(excerpt.endsWith("word…"), excerpt);
	}

	@Test
	void aShortText_StaysWhole_AndALongOne_IsCutAtTheLastSpace() {
		assertEquals("Add feeds", PostText.shorten("Add feeds", 20));
		assertEquals("Add feeds to…", PostText.shorten("Add feeds to Yui today", 15));
	}
}
