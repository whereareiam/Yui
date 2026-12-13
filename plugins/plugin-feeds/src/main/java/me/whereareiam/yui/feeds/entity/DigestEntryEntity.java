package me.whereareiam.yui.feeds.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.feeds.api.type.EventKind;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;

/**
 * A star, fork or watch a route with a digest gathered, until its digest is posted.
 */
@Getter
@Entity
@Table(name = "feeds_digest_entries")
@NoArgsConstructor
@AllArgsConstructor
public class DigestEntryEntity {
	@Id
	@Column(length = 36)
	private @Nullable String id;

	@Column(length = 64)
	private @Nullable String route;

	@Enumerated(EnumType.STRING)
	@Column(length = 32)
	private @Nullable EventKind kind;

	@Column(name = "project_name")
	private @Nullable String projectName;

	@Column(name = "project_url", length = 1024)
	private @Nullable String projectUrl;

	private @Nullable String sender;

	@Column(name = "received_at")
	private @Nullable Instant receivedAt;
}
