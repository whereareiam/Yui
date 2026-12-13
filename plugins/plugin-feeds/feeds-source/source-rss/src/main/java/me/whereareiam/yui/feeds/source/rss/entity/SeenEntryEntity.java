package me.whereareiam.yui.feeds.source.rss.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * An entry of a polled feed seen before, by the SHA-256 of its id.
 */
@Getter
@Entity
@Table(name = "feeds_rss_entries")
@NoArgsConstructor
public class SeenEntryEntity {
	@Id
	@Column(length = 130)
	private @Nullable String id;

	@Column(length = 64)
	private @Nullable String feed;

	@Column(length = 64)
	private @Nullable String entry;

	/**
	 * @param feed  the feed's name
	 * @param entry the SHA-256 of the entry's id, in hexadecimal
	 */
	public SeenEntryEntity(@NotNull String feed, @NotNull String entry) {
		this.id = feed + ":" + entry;
		this.feed = feed;
		this.entry = entry;
	}
}
