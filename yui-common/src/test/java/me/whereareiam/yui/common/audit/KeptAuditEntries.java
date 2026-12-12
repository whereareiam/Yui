package me.whereareiam.yui.common.audit;

import me.whereareiam.yui.api.persistence.core.AuditPersistence;
import me.whereareiam.yui.api.type.AuditCategory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Keeps audit entries in a list instead of the database, for tests to read what was kept.
 */
final class KeptAuditEntries implements AuditPersistence {
	private final List<Record> records = new ArrayList<>();

	@Override
	public void save(@NotNull Record record) {
		records.add(record);
	}

	@Override
	public @NotNull List<Record> search(@Nullable AuditCategory category, @Nullable String entry, int limit) {
		return records.stream()
				.filter(record -> category == null || record.getCategory() == category)
				.filter(record -> entry == null || record.getEntry().contains(entry))
				.limit(limit)
				.toList();
	}

	@Override
	public int removeBefore(@NotNull Instant instant) {
		int before = records.size();
		records.removeIf(record -> record.getPostedAt().isBefore(instant));

		return before - records.size();
	}

	List<Record> records() {
		return List.copyOf(records);
	}
}
