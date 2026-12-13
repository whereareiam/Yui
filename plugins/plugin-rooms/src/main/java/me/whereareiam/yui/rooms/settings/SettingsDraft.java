package me.whereareiam.yui.rooms.settings;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Admission;
import me.whereareiam.yui.rooms.type.Departure;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * The answers of a room's Settings dialog: the setup as the pages changed it so far, starting from the room's, and what
 * the pages offer to pick from. Roles and languages picked stay while the owner tries another rule; the setup the
 * answers make keeps only what its rule uses.
 */
@Getter
public final class SettingsDraft {
	/**
	 * The room's channel, by id.
	 */
	private final long channel;

	private final @NotNull SettingsChoices choices;

	private @NotNull Setup setup;

	/**
	 * The limit as the owner wrote it, when it was no number Discord takes; null when it was.
	 */
	@Setter
	private @Nullable String badLimit;

	public SettingsDraft(long channel, @NotNull Setup setup, @NotNull SettingsChoices choices) {
		this.channel = channel;
		this.setup = setup;
		this.choices = choices;
	}

	/**
	 * Changes the setup.
	 *
	 * @param change what changes
	 */
	public void change(@NotNull UnaryOperator<Setup.SetupBuilder> change) {
		setup = change.apply(setup.toBuilder()).build();
	}

	/**
	 * @return the setup the answers make
	 */
	public @NotNull Setup toSetup() {
		Admission admission = setup.getAdmission();
		return setup.toBuilder()
				.clearRoles().roles(admission == Admission.ROLES ? setup.getRoles() : Set.of())
				.clearLanguages().languages(admission == Admission.LANGUAGES ? setup.getLanguages() : Set.of())
				.visible(admission == Admission.EVERYONE || setup.isVisible())
				.heir(setup.getDeparture() == Departure.PASS_TO ? setup.getHeir() : 0)
				.build();
	}
}
