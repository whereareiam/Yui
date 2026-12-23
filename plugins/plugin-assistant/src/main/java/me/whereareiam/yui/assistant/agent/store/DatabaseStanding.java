package me.whereareiam.yui.assistant.agent.store;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.feature.standing.StandingStore;
import me.whereareiam.parley.feature.standing.model.Regard;
import me.whereareiam.yui.assistant.entity.StandingEntity;
import me.whereareiam.yui.assistant.repository.StandingRepository;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Optional;

/**
 * How one agent regards members, in the table {@code assistant_standing}.
 */
@RequiredArgsConstructor
public final class DatabaseStanding implements StandingStore {
	private final @NotNull StandingRepository repository;
	private final @NotNull String agent;

	@Override
	public @NotNull Optional<Regard> regard(@NotNull String speakerId) {
		return repository.findById(id(speakerId))
				.map(kept -> new Regard(kept.getPoints(), Objects.requireNonNull(kept.getSince()), kept.getForgivenAt()));
	}

	@Override
	public void save(@NotNull String speakerId, @NotNull Regard regard) {
		repository.save(new StandingEntity(id(speakerId), regard.getPoints(), regard.getSince(), regard.getForgivenAt()));
	}

	private String id(String speakerId) {
		return agent + ":" + speakerId;
	}
}
