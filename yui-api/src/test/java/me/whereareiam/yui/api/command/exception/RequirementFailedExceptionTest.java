package me.whereareiam.yui.api.command.exception;

import me.whereareiam.conditia.result.Reason;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.NoTexts;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RequirementFailedExceptionTest {
	private record NotOwned(String product) implements Reason {
		@Override
		public @NotNull Map<String, String> values() {
			return Map.of("product", product);
		}
	}

	@Test
	void theReasonOfAPluginsConditionIsATextOfThePlugin() {
		Message reason = RequirementFailedException.reason(failed("shop:owns", new NotOwned("Hat")), new KeyTextService()).orElseThrow();

		assertEquals("shop.conditions.owns.not-owned", reason.getKey());
		assertEquals("Hat", reason.getValues().get("product").plain());
	}

	@Test
	void theReasonOfYuisOwnConditionIsAmongItsCommandTexts() {
		Message reason = RequirementFailedException.reason(failed("owns", new NotOwned("Hat")), new KeyTextService()).orElseThrow();

		assertEquals("commands.error.requirement.reasons.owns.not-owned", reason.getKey());
	}

	@Test
	void aReasonNobodyWroteIsNone() {
		assertEquals(Optional.empty(), RequirementFailedException.reason(failed("shop:owns", new NotOwned("Hat")), new NoTexts()));
		assertEquals(Optional.empty(), RequirementFailedException.reason(failed("shop:owns", null), new KeyTextService()));
	}

	private static Verdict failed(String condition, Reason reason) {
		return new Verdict.Failed("shop.requires[0]", condition, List.of(), Optional.ofNullable(reason));
	}
}
