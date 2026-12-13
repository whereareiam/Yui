package me.whereareiam.yui.rooms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Admission;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * A {@link Setup} in the columns of a row: of a room, of a member's last setup or of a preset.
 */
@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SetupColumns {
	@Column(name = "room_name", length = Setup.NAME_LENGTH)
	private @Nullable String name;

	@Column(name = "user_limit", nullable = false)
	private int limit;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private Admission admission;

	@Convert(converter = IdsConverter.class)
	@Column(nullable = false, length = 1000)
	private Set<Long> roles;

	@Convert(converter = LanguagesConverter.class)
	@Column(nullable = false, length = 500)
	private Set<DiscordLocale> languages;

	@Column(nullable = false)
	private boolean visible;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private Departure departure;

	@Column(name = "heir_id", nullable = false)
	private long heir;

	private SetupColumns(@NotNull Setup setup) {
		this.name = setup.getName();
		this.limit = setup.getLimit();
		this.admission = setup.getAdmission();
		this.roles = Set.copyOf(setup.getRoles());
		this.languages = Set.copyOf(setup.getLanguages());

		this.visible = setup.isVisible();
		this.departure = setup.getDeparture();
		this.heir = setup.getHeir();
	}

	public static @NotNull SetupColumns of(@NotNull Setup setup) {
		return new SetupColumns(setup);
	}

	public @NotNull Setup toSetup() {
		return Setup.builder()
				.name(name)
				.limit(limit)
				.admission(admission)
				.roles(roles)
				.languages(languages)
				.visible(visible)
				.departure(departure)
				.heir(heir)
				.build();
	}
}
