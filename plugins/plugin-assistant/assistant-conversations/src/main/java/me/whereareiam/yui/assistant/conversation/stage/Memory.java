package me.whereareiam.yui.assistant.conversation.stage;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.assistant.agent.store.Stores;
import me.whereareiam.yui.assistant.entity.NoteEntity;
import me.whereareiam.yui.assistant.entity.StandingEntity;
import me.whereareiam.yui.assistant.entity.TurnEntity;
import me.whereareiam.yui.assistant.repository.NoteRepository;
import me.whereareiam.yui.assistant.repository.StandingRepository;
import me.whereareiam.yui.assistant.repository.TurnRepository;
import net.dv8tion.jda.api.JDA;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.domain.Limit;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * What the agents of one conversation keep, in memory.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class Memory {
	/**
	 * The stores of a conversation's agents.
	 *
	 * @param standing how they regard the people in it
	 * @param jda      where the channel's history is read
	 * @return the stores
	 */
	static @NotNull Stores stores(@NotNull StandingRepository standing, @NotNull JDA jda) {
		return new Stores(standing, new Notes(), new Turns(), jda);
	}

	static final class Regards extends InMemoryRepository<StandingEntity, String> implements StandingRepository {
		Regards() {
			super(StandingEntity::getId);
		}
	}

	private static final class Notes extends InMemoryRepository<NoteEntity, Object> implements NoteRepository {
		private Notes() {
			super(note -> note);
		}

		@Override
		public List<NoteEntity> findByAgentAndMemberIdOrderByIdDesc(String agent, String memberId, Limit limit) {
			Predicate<NoteEntity> own = note -> Objects.equals(note.getAgent(), agent) && Objects.equals(note.getMemberId(), memberId);

			return findAll(own).reversed().stream().limit(limit.max()).toList();
		}
	}

	private static final class Turns extends InMemoryRepository<TurnEntity, Object> implements TurnRepository {
		private Turns() {
			super(turn -> turn);
		}

		@Override
		public List<TurnEntity> findByAgentAndMemberIdOrderByIdDesc(String agent, String memberId, Limit limit) {
			Predicate<TurnEntity> own = turn -> Objects.equals(turn.getAgent(), agent) && Objects.equals(turn.getMemberId(), memberId);

			return findAll(own).reversed().stream().limit(limit.max()).toList();
		}
	}
}
