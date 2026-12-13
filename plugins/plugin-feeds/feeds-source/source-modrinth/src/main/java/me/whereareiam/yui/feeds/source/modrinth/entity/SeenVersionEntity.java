package me.whereareiam.yui.feeds.source.modrinth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A version of a polled project seen before.
 */
@Getter
@Entity
@Table(name = "feeds_modrinth_versions")
@NoArgsConstructor
public class SeenVersionEntity {
	@Id
	@Column(length = 160)
	private @Nullable String id;

	@Column(length = 64)
	private @Nullable String project;

	@Column(name = "version_id", length = 64)
	private @Nullable String versionId;

	/**
	 * @param project   the project, by its id at Modrinth
	 * @param versionId the version's id
	 */
	public SeenVersionEntity(@NotNull String project, @NotNull String versionId) {
		this.id = project + ":" + versionId;
		this.project = project;
		this.versionId = versionId;
	}
}
