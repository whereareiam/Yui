package me.whereareiam.yui.feeds.source.rss;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.feeds.source.rss.model.NewsEntry;
import me.whereareiam.yui.feeds.source.rss.model.NewsFeed;
import me.whereareiam.yui.feeds.source.rss.type.FeedElement;
import me.whereareiam.yui.feeds.source.rss.type.LinkRelation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * Reads a news feed, RSS 2.0, RSS 1.0 or Atom, by its elements' names alone, whatever their namespace. It reads no
 * document type and no outside entity, so a feed cannot make Yui fetch or read anything else.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class NewsFeedReader {
	private final List<NewsEntry> entries = new ArrayList<>();
	private final StringBuilder text = new StringBuilder();
	private @Nullable String title;
	private @Nullable String link;
	private @Nullable Entry entry;

	/**
	 * @param document the feed as it was fetched
	 * @return the feed
	 * @throws IOException when it is no XML
	 */
	static @NotNull NewsFeed read(byte @NotNull [] document) throws IOException {
		XMLInputFactory factory = XMLInputFactory.newFactory();
		factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
		factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);

		try {
			XMLStreamReader xml = factory.createXMLStreamReader(new ByteArrayInputStream(document));
			NewsFeedReader reader = new NewsFeedReader();
			while (xml.hasNext()) reader.next(xml, xml.next());

			return new NewsFeed(reader.title, reader.link, reader.entries);
		} catch (XMLStreamException malformed) {
			throw new IOException("The feed is no XML: " + malformed.getMessage(), malformed);
		}
	}

	private void next(XMLStreamReader xml, int event) {
		switch (event) {
			case XMLStreamConstants.START_ELEMENT -> start(xml);
			case XMLStreamConstants.CHARACTERS, XMLStreamConstants.CDATA -> text.append(xml.getText());
			case XMLStreamConstants.END_ELEMENT -> end(FeedElement.of(xml.getLocalName()));
			default -> {
			}
		}
	}

	private void start(XMLStreamReader xml) {
		FeedElement element = FeedElement.of(xml.getLocalName());
		text.setLength(0);
		if (element == FeedElement.ITEM || element == FeedElement.ENTRY) entry = new Entry();
		if (element != FeedElement.LINK) return;

		String href = xml.getAttributeValue(null, "href");
		LinkRelation relation = LinkRelation.of(xml.getAttributeValue(null, "rel"));
		if (href != null && relation == LinkRelation.ALTERNATE) found(FeedElement.LINK, href);
	}

	private void end(FeedElement element) {
		String value = text.toString().strip();
		text.setLength(0);

		if ((element == FeedElement.ITEM || element == FeedElement.ENTRY) && entry != null) {
			entries.add(entry.build());
			entry = null;
			return;
		}

		if (!value.isEmpty()) found(element, value);
	}

	private void found(FeedElement element, String value) {
		if (entry != null) {
			entry.found(element, value);
			return;
		}

		if (element == FeedElement.TITLE) title = Objects.requireNonNullElse(title, value);
		if (element == FeedElement.LINK) link = Objects.requireNonNullElse(link, value);
	}

	private static final class Entry {
		private @Nullable String id;
		private @Nullable String title;
		private @Nullable String link;
		private @Nullable String summary;
		private @Nullable String content;
		private @Nullable String author;

		void found(FeedElement element, String value) {
			switch (element) {
				case GUID, ID -> id = Objects.requireNonNullElse(id, value);
				case TITLE -> title = Objects.requireNonNullElse(title, value);
				case LINK -> link = Objects.requireNonNullElse(link, value);
				case DESCRIPTION, SUMMARY -> summary = Objects.requireNonNullElse(summary, value);
				case ENCODED, CONTENT -> content = Objects.requireNonNullElse(content, value);
				case AUTHOR, CREATOR, NAME -> author = Objects.requireNonNullElse(author, value);
				default -> {
				}
			}
		}

		NewsEntry build() {
			String key = Stream.of(id, link, title).filter(Objects::nonNull).findFirst().orElse("");

			return NewsEntry.builder()
					.id(key)
					.title(title)
					.link(link)
					.summary(summary == null ? content : summary)
					.author(author)
					.build();
		}
	}
}
