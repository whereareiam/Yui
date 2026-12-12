package me.whereareiam.yui.assistant.agent.store;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.feature.standing.StandingStore;
import me.whereareiam.yui.assistant.entity.StandingEntity;
import me.whereareiam.yui.assistant.repository.StandingRepository;
import org.jetbrains.annotations.NotNull;

/**
 * The points one agent keeps for members, in the table {@code assistant_standing}.
 */
@RequiredArgsConstructor
public final class DatabaseStanding implements StandingStore {
	private final @NotNull StandingRepository repository;
	private final @NotNull String agent;

	@Override
	public int points(@NotNull String speakerId) {
		return repository.findById(id(speakerId)).map(StandingEntity::getPoints).orElse(0);
	}

	@Override
	public void save(@NotNull String speakerId, int points) {
		repository.save(new StandingEntity(id(speakerId), points));
	}

	private String id(String speakerId) {
		return agent + ":" + speakerId;
	}
}
