package me.whereareiam.yui.assistant.transcript;

import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.parley.model.chat.Utterance;
import me.whereareiam.yui.assistant.entity.TurnEntity;
import me.whereareiam.yui.assistant.repository.TurnRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Limit;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MemberTranscriptTest {
	private static final Speaker ANN = new Speaker("42", "Ann");
	private static final Speaker YUI = new Speaker("Yui", "Yui");
	private static final Instant NOON = Instant.parse("2026-12-13T12:00:00Z");

	@Test
	void aMembersTurns_ComeBackOldestFirstWithWhenTheyWereWritten() {
		MemberTranscript transcript = new MemberTranscript(new ListedTurns(), "chatty");
		ChatScope ann = ChatScope.member("42");
		transcript.record(ann, Utterance.member(ANN, "hi", NOON));
		transcript.record(ann, Utterance.agent(YUI, "Hello Ann", NOON.plusSeconds(3)));
		transcript.record(ann, Utterance.member(ANN, "how are you?", NOON.plusSeconds(60)));

		List<Utterance> recent = transcript.recent(new Exchange("m", ann, ANN, "?"), 2);

		Speaker yui = new Speaker("42", "Yui");
		assertEquals(List.of(new Utterance(yui, "Hello Ann", true, NOON.plusSeconds(3)),
				Utterance.member(ANN, "how are you?", NOON.plusSeconds(60))), recent);
	}

	// The turns in the order they were saved, the newest last.
	private static final class ListedTurns implements TurnRepository {
		private final List<TurnEntity> turns = new ArrayList<>();

		@Override
		public List<TurnEntity> findByAgentAndMemberIdOrderByIdDesc(String agent, String memberId, Limit limit) {
			return turns.reversed().stream()
					.filter(turn -> agent.equals(turn.getAgent()) && memberId.equals(turn.getMemberId()))
					.limit(limit.max())
					.toList();
		}

		@Override
		public TurnEntity save(TurnEntity turn) {
			turns.add(Objects.requireNonNull(turn));

			return turn;
		}
	}
}
