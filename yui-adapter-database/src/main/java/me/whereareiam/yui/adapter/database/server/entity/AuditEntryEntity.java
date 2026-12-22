package me.whereareiam.yui.adapter.database.server.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.whereareiam.yui.api.type.AuditCategory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;

/**
 * A row of {@code yui_audit_entries}: one entry of the audit log as {@code AuditPersistenceAdapter} stores and searches
 * it. The database numbers the rows, so a new entry has no id until it is saved.
 */
@Getter
@Setter
@Entity
@Table(name = "yui_audit_entries")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditEntryEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private @Nullable Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private @NotNull AuditCategory category;

	@Column(nullable = false, length = 128)
	private @NotNull String entry;

	@Column(name = "posted_at", nullable = false)
	private @NotNull Instant postedAt;

	@Column(nullable = false, length = 4000)
	private @NotNull String content;

	/**
	 * Makes an entry that is not saved yet.
	 *
	 * @param category the category the entry is filed under
	 * @param entry    the entry's key, such as {@code member.kick}
	 * @param postedAt when the entry was posted
	 * @param content  the entry's text, no longer than its column
	 */
	public AuditEntryEntity(
			@NotNull AuditCategory category,
			@NotNull String entry,
			@NotNull Instant postedAt,
			@NotNull String content
	) {
		this.category = category;
		this.entry = entry;
		this.postedAt = postedAt;
		this.content = content;
	}
}
