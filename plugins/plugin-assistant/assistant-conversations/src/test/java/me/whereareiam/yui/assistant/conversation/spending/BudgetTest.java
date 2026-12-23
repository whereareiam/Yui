package me.whereareiam.yui.assistant.conversation.spending;

import me.whereareiam.yui.assistant.conversation.spending.exception.TokensSpentException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(10)
class BudgetTest {
	private final Budget budget = new Budget(100);

	@Test
	void aRequestThatWouldNotFit_IsRefusedBeforeTheMostIsReached_AndEndsTheRun() {
		answered(budget.request("haiku"), 60);

		assertThrows(TokensSpentException.class, () -> budget.request("haiku"));

		assertTrue(budget.isSpent());
		assertTrue(budget.toString().startsWith("60 of at most 100 tokens"), budget::toString);
	}

	@Test
	void aRequestWithoutRoomBesideARunningOne_WaitsForItsEnd() throws Exception {
		answered(budget.request("haiku"), 40);
		Budget.Request running = budget.request("haiku");

		CompletableFuture<Budget.Request> waiting = CompletableFuture.supplyAsync(() -> budget.request("haiku"));
		assertThrows(TimeoutException.class, () -> waiting.get(200, TimeUnit.MILLISECONDS));
		answered(running, 10);

		answered(waiting.get(), 40);
		assertTrue(budget.toString().startsWith("90 of at most 100 tokens"), budget::toString);
	}

	@Test
	void aModelsFirstRequest_IsWaitedForBeforeItsSecond_ButNotByAnother() throws Exception {
		Budget.Request first = budget.request("haiku");
		answered(budget.request("jev"), 1);

		CompletableFuture<Budget.Request> second = CompletableFuture.supplyAsync(() -> budget.request("haiku"));
		assertThrows(TimeoutException.class, () -> second.get(200, TimeUnit.MILLISECONDS));
		answered(first, 30);

		answered(second.get(), 30);
		assertFalse(budget.isSpent());
	}

	@Test
	void aRequestThatFailed_LeavesItsRoomToTheNext() {
		try (Budget.Request failed = budget.request("haiku")) {
			failed.fail(new IllegalStateException("down"));
		}

		answered(budget.request("haiku"), 30);

		assertTrue(budget.failures().getFirst().contains("down"));
	}

	private static void answered(Budget.Request request, long tokens) {
		request.spend("input", tokens);
		request.close();
	}
}
