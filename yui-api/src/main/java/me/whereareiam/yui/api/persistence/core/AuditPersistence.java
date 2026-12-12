package me.whereareiam.yui.api.persistence.core;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import me.whereareiam.yui.api.type.AuditCategory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.List;

/**
 * Keeps the audit trail in the database, when {@code audit.yml}'s {@code store} says so, for {@code /audit} to search.
 */
public interface AuditPersistence {
	/**
	 * @param record the entry to keep
	 */
	void save(@NotNull Record record);

	/**
	 * @param category only entries of this category, or any
	 * @param entry    only entries whose name contains this, or any
	 * @param limit    at most this many, the newest first
	 * @return the matching entries
	 */
	@NotNull List<Record> search(@Nullable AuditCategory category, @Nullable String entry, int limit);

	/**
	 * @return how many entries posted before the instant were removed
	 */
	int removeBefore(@NotNull Instant instant);

	/**
	 * One kept entry of the audit trail.
	 */
	@Getter
	@ToString
	@EqualsAndHashCode
	@RequiredArgsConstructor
	final class Record {
		/**
		 * Its category.
		 */
		private final @NotNull AuditCategory category;

		/**
		 * Its name, such as {@code member.join}.
		 */
		private final @NotNull String entry;

		/**
		 * When it was posted.
		 */
		private final @NotNull Instant postedAt;

		/**
		 * What it said, as plain text.
		 */
		private final @NotNull String content;
	}
}
