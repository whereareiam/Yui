package me.whereareiam.yui.assistant.behaviour;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.conditia.model.Situation;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The situational pieces of an agent's behaviour for one message: each whose conditions hold for the message and its
 * author adds its paragraph.
 */
@Slf4j
@RequiredArgsConstructor
public final class SituationalFeature implements AgentFeature {
	private final @NotNull List<Piece> pieces;
	private final @NotNull Situation situation;

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		List<String> paragraphs = new ArrayList<>();
		for (Piece piece : pieces) {
			Verdict verdict = piece.getWhen().check(situation);
			if (verdict instanceof Verdict.Broken broken) log.warn("[Assistant] The piece {} broke", broken.path(), broken.error());
			if (verdict.passed()) paragraphs.add(piece.getSay());
		}

		return new Contribution(paragraphs, List.of());
	}
}
