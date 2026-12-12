package me.whereareiam.yui.assistant.transcript;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.Transcript;
import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.parley.model.chat.Utterance;
import me.whereareiam.yui.assistant.entity.TurnEntity;
import me.whereareiam.yui.assistant.repository.TurnRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.domain.Limit;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

/**
 * The history of an agent of scope {@code member}: each member's own talk with it, wherever it took place, kept in
 * the table {@code assistant_turns}, since no channel holds it.
 */
@RequiredArgsConstructor
public final class MemberTranscript implements Transcript {
	private final @NotNull TurnRepository repository;
	private final @NotNull String agent;
	private final @NotNull Clock clock;

	@Override
	public @NotNull List<Utterance> recent(@NotNull Exchange exchange, int limit) {
		String member = exchange.getScope().getId();
		List<TurnEntity> turns = repository.findByAgentAndMemberIdOrderByIdDesc(agent, member, Limit.of(limit));

		return turns.reversed().stream().map(MemberTranscript::utterance).toList();
	}

	@Override
	public void record(@NotNull ChatScope scope, @NotNull Utterance utterance) {
		repository.save(new TurnEntity(agent, scope.getId(), utterance, clock.instant()));
	}

	private static Utterance utterance(TurnEntity turn) {
		Speaker speaker = new Speaker(Objects.requireNonNull(turn.getMemberId()), Objects.requireNonNull(turn.getSpeaker()));

		return new Utterance(speaker, Objects.requireNonNull(turn.getText()), turn.isFromAgent());
	}
}
