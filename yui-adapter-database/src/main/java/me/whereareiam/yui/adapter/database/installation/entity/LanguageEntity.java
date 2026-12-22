package me.whereareiam.yui.adapter.database.installation.entity;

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
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * A row of {@code yui_languages}: a language Yui offers. A user's languages in {@link FluctlightEntity} refer to these
 * rows, which are equal when their ids are.
 */
@Getter
@Setter
@Entity
@Table(name = "yui_languages")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LanguageEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	@Column(nullable = false, unique = true)
	@Enumerated(EnumType.STRING)
	private @NotNull DiscordLocale locale;

	/**
	 * Makes a language that is not saved yet.
	 *
	 * @param locale the language's locale
	 */
	public LanguageEntity(@NotNull DiscordLocale locale) {
		this.locale = locale;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof LanguageEntity other)) return false;
		return Objects.equals(id, other.id);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id);
	}
}
