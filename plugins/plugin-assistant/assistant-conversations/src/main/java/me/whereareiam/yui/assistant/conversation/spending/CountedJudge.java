package me.whereareiam.yui.assistant.conversation.spending;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.exception.JudgeFailedException;
import me.whereareiam.parley.judge.Judge;
import me.whereareiam.parley.judge.JudgeProtocol;
import me.whereareiam.parley.model.judge.Estimate;
import me.whereareiam.parley.model.provider.ProviderSettings;
import org.jetbrains.annotations.NotNull;

/**
 * A judging protocol whose requests count towards a {@link Budget}.
 */
@RequiredArgsConstructor
public final class CountedJudge implements JudgeProtocol {
	private final @NotNull JudgeProtocol protocol;
	private final @NotNull Budget budget;

	@Override
	public @NotNull String name() {
		return protocol.name();
	}

	@Override
	public @NotNull Judge judge(@NotNull ProviderSettings provider, @NotNull String model) {
		Judge built = protocol.judge(provider, model);

		return (scene, question) -> {
			budget.check();
			try {
				Estimate estimate = built.estimate(scene, question);
				budget.spend(model + " input", estimate.getUsage().getInput());
				budget.spend(model + " output", estimate.getUsage().getOutput());

				return estimate;
			} catch (JudgeFailedException failure) {
				budget.fail(failure);
				throw failure;
			}
		};
	}
}
