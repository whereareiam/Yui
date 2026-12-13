package me.whereareiam.yui.feeds.source.rss;

import me.whereareiam.yui.feeds.source.rss.model.NewsEntry;
import me.whereareiam.yui.feeds.source.rss.model.NewsFeed;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Reads RSS and Atom feeds alike.
 */
class NewsFeedReaderTest {
	@Test
	void anRssFeed_IsReadWithItsItems() throws IOException {
		NewsFeed feed = read("""
				<?xml version="1.0"?>
				<rss version="2.0" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:content="http://purl.org/rss/1.0/modules/content/">
				  <channel>
				    <title>Yui news</title>
				    <link>https://yui.example.org</link>
				    <item>
				      <title>Feeds are here</title>
				      <link>https://yui.example.org/feeds</link>
				      <guid>post-1</guid>
				      <dc:creator>Asuna</dc:creator>
				      <content:encoded><![CDATA[<p>Posts <b>events</b></p>]]></content:encoded>
				    </item>
				  </channel>
				</rss>
				""");

		assertEquals("Yui news", feed.getTitle());
		assertEquals("https://yui.example.org", feed.getLink());
		NewsEntry entry = feed.getEntries().getFirst();
		assertEquals("post-1", entry.getId());
		assertEquals("Feeds are here", entry.getTitle());
		assertEquals("Asuna", entry.getAuthor());
		assertEquals("<p>Posts <b>events</b></p>", entry.getSummary());
	}

	@Test
	void anAtomFeed_TakesTheAlternateLink() throws IOException {
		NewsFeed feed = read("""
				<feed xmlns="http://www.w3.org/2005/Atom">
				  <title>Yui</title>
				  <link rel="self" href="https://yui.example.org/atom.xml"/>
				  <link href="https://yui.example.org"/>
				  <entry>
				    <id>urn:post:2</id>
				    <title>Digests</title>
				    <link rel="alternate" href="https://yui.example.org/digests"/>
				    <author><name>Kirito</name></author>
				    <summary>Stars summed up.</summary>
				  </entry>
				</feed>
				""");

		assertEquals("https://yui.example.org", feed.getLink());
		NewsEntry entry = feed.getEntries().getFirst();
		assertEquals("urn:post:2", entry.getId());
		assertEquals("https://yui.example.org/digests", entry.getLink());
		assertEquals("Kirito", entry.getAuthor());
		assertEquals("Stars summed up.", entry.getSummary());
	}

	@Test
	void aDocumentThatIsNoXml_OrHasADocumentType_IsRefused() {
		assertThrows(IOException.class, () -> read("<html"));
		assertThrows(IOException.class, () -> read("""
				<?xml version="1.0"?>
				<!DOCTYPE rss [<!ENTITY secret SYSTEM "file:///etc/passwd">]>
				<rss><channel><title>&secret;</title></channel></rss>
				"""));
	}

	private static NewsFeed read(String document) throws IOException {
		return NewsFeedReader.read(document.getBytes(StandardCharsets.UTF_8));
	}
}
