package me.whereareiam.yui.assistant.behaviour;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.feature.trigger.conditia.TriggerParts;
import me.whereareiam.parley.feature.trigger.model.Heard;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import me.whereareiam.yui.api.permission.RequirementChecks;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * The situational pieces of an agent's behaviour for one message: each whose conditions held for the message and its
 * author adds its paragraph.
 */
@Slf4j
@RequiredArgsConstructor
public final class SituationalFeature implements AgentFeature {
	private final @NotNull List<String> paragraphs;

	/**
	 * Checks an agent's pieces against a message, through Yui's {@link RequirementChecks}, which builds its author as
	 * the actor and never waits on Discord.
	 *
	 * @param pieces  the agent's pieces
	 * @param checks  Yui's checks
	 * @param message the message
	 * @param heard   the message as the pieces judge it
	 * @return completes with the feature of the pieces that held
	 */
	public static @NotNull CompletableFuture<SituationalFeature> of(
			@NotNull List<Piece> pieces,
			@NotNull RequirementChecks checks,
			@NotNull Message message,
			@NotNull Heard heard
	) {
		List<CompletableFuture<String>> held = pieces.stream()
				.map(piece -> checks.check(piece.getWhen(), message, situation -> situation.and(TriggerParts.HEARD, heard))
						.thenApply(verdict -> passed(piece, verdict)))
				.toList();

		return CompletableFuture.allOf(held.toArray(CompletableFuture[]::new))
				.thenApply(done -> new SituationalFeature(held.stream().map(CompletableFuture::join).filter(Objects::nonNull).toList()));
	}

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		return new Contribution(paragraphs, List.of());
	}

	private static String passed(Piece piece, Verdict verdict) {
		if (verdict instanceof Verdict.Broken broken) log.warn("[Assistant] The piece {} broke", broken.path(), broken.error());

		return verdict.passed() ? piece.getSay() : null;
	}
}
