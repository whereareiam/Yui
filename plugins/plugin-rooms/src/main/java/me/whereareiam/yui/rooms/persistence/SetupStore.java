package me.whereareiam.yui.rooms.persistence;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.rooms.entity.LastSetupEntity;
import me.whereareiam.yui.rooms.entity.PresetEntity;
import me.whereareiam.yui.rooms.entity.SetupColumns;
import me.whereareiam.yui.rooms.model.Preset;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.repository.LastSetupRepository;
import me.whereareiam.yui.rooms.repository.PresetRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * What members keep of their setups: the last one, which their next room starts from, and the ones they saved by
 * name, up to the number {@code rooms.yml} allows.
 */
@Component
@RequiredArgsConstructor
public class SetupStore {
	private final @NotNull LastSetupRepository last;
	private final @NotNull PresetRepository presets;

	/**
	 * @param member a member, by user id
	 * @return the setup of their last room, if they had one
	 */
	@Transactional(readOnly = true)
	public @NotNull Optional<Setup> last(long member) {
		return last.findById(member).map(entity -> entity.getSetup().toSetup());
	}

	/**
	 * Keeps a member's setup as the one their next room starts from.
	 *
	 * @param member the member, by user id
	 * @param setup  the setup
	 */
	@Transactional
	public void remember(long member, @NotNull Setup setup) {
		last.save(new LastSetupEntity(member, SetupColumns.of(setup)));
	}

	/**
	 * @param member a member, by user id
	 * @return their presets, by name
	 */
	@Transactional(readOnly = true)
	public @NotNull List<Preset> presets(long member) {
		return presets.findByUserIdOrderByPreset(member).stream()
				.map(entity -> new Preset(entity.getPreset(), entity.getSetup().toSetup()))
				.toList();
	}

	/**
	 * @param member a member, by user id
	 * @param name   a preset's name
	 * @return their preset of that name, case ignored
	 */
	@Transactional(readOnly = true)
	public @NotNull Optional<Preset> preset(long member, @NotNull String name) {
		return presets(member).stream().filter(preset -> preset.getName().equalsIgnoreCase(name.strip())).findFirst();
	}

	/**
	 * Saves a setup as a member's preset; one of the same name, case ignored, is replaced.
	 *
	 * @param member the member, by user id
	 * @param name   the preset's name
	 * @param setup  the setup
	 * @param most   the most presets a member keeps
	 * @return whether it was saved, or refused because the member keeps the most already
	 */
	@Transactional
	public boolean save(long member, @NotNull String name, @NotNull Setup setup, int most) {
		String clean = Preset.cleanName(name);
		Optional<Preset> same = preset(member, clean);
		if (same.isEmpty() && presets(member).size() >= most) return false;

		same.ifPresent(preset -> presets.deleteById(new PresetEntity.Key(member, preset.getName())));
		presets.save(new PresetEntity(member, clean, SetupColumns.of(setup.toBuilder().heir(0).build())));

		return true;
	}

	/**
	 * Deletes a member's preset.
	 *
	 * @param member the member, by user id
	 * @param name   the preset's name, as kept
	 */
	@Transactional
	public void delete(long member, @NotNull String name) {
		presets.deleteById(new PresetEntity.Key(member, name));
	}
}
