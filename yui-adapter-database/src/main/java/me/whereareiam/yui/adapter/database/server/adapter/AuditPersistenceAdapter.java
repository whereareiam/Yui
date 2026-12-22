package me.whereareiam.yui.adapter.database.server.adapter;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.server.entity.AuditEntryEntity;
import me.whereareiam.yui.adapter.database.server.repository.AuditEntryRepository;
import me.whereareiam.yui.api.persistence.core.AuditPersistence;
import me.whereareiam.yui.api.type.AuditCategory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Keeps audit entries in {@code yui_audit_entries}; a text longer than the column is cut.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class AuditPersistenceAdapter implements AuditPersistence {
	private static final int CONTENT = 4000;

	private final @NotNull AuditEntryRepository entries;

	@Override
	public void save(@NotNull Record record) {
		String content = record.getContent().length() > CONTENT ? record.getContent().substring(0, CONTENT) : record.getContent();
		entries.save(new AuditEntryEntity(record.getCategory(), record.getEntry(), record.getPostedAt(), content));
	}

	@Override
	@Transactional(readOnly = true)
	public @NotNull List<Record> search(@Nullable AuditCategory category, @Nullable String entry, int limit) {
		// Always concrete values: PostgreSQL cannot type a null parameter.
		Set<AuditCategory> categories = category == null ? EnumSet.allOf(AuditCategory.class) : EnumSet.of(category);
		String pattern = "%" + (entry == null ? "" : entry) + "%";

		return entries.search(categories, pattern, PageRequest.of(0, limit)).stream()
				.map(found -> new Record(found.getCategory(), found.getEntry(), found.getPostedAt(), found.getContent()))
				.toList();
	}

	@Override
	public int removeBefore(@NotNull Instant instant) {
		return entries.deleteBefore(instant);
	}
}
