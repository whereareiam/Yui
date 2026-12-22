package me.whereareiam.yui.adapter.database.installation.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * JPA entity for persisting Fluctlight custom data to the database.
 * <p>
 * This entity stores only the facts Yui keeps about a user (their languages).
 * JDA User data is never persisted and is always retrieved from JDA's cache.
 */
@Getter
@Setter
@Entity
@Table(name = "yui_fluctlights")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FluctlightEntity {
	@Id
	private long id;

	@ManyToOne
	@JoinColumn(name = "language_id")
	private @Nullable LanguageEntity primaryLanguage;

	@ManyToMany
	@JoinTable(
			name = "yui_fluctlights_languages",
			joinColumns = @JoinColumn(name = "fluctlight_id"),
			inverseJoinColumns = @JoinColumn(name = "language_id"))
	private @Nullable Set<LanguageEntity> additionalLanguages;

	/**
	 * Makes the facts of a user that has none stored yet.
	 *
	 * @param id the user's Discord id
	 */
	public FluctlightEntity(long id) {
		this.id = id;
	}
}
