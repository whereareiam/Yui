package me.whereareiam.yui.identica.connection.network;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.identica.protocol.ResultStatus;
import me.whereareiam.yui.identica.protocol.model.AccountState;
import me.whereareiam.yui.identica.protocol.model.Result;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.List;

/**
 * Makes one answer of those of several instances, of which only one may know the player: the best counts, and an account
 * is online when any of them says so.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class BestResult {
	/**
	 * @param results the answers, at least one
	 * @return the one that counts
	 */
	static @NotNull Result of(@NotNull List<Result> results) {
		Result best = results.stream().min(Comparator.comparingInt(result -> rank(result.getStatus()))).orElseThrow();
		if (best.getAccounts().isEmpty()) return best;

		List<AccountState> online = results.stream()
				.flatMap(result -> result.getAccounts().stream())
				.filter(AccountState::isOnline)
				.toList();

		List<AccountState> accounts = best.getAccounts().stream()
				.map(account -> online.stream().filter(other -> other.getId().equals(account.getId())).findFirst().orElse(account))
				.toList();

		return best.toBuilder().clearAccounts().accounts(accounts).build();
	}

	private static int rank(ResultStatus status) {
		return switch (status) {
			case OK -> 0;
			case ASK_IN_GAME -> 1;
			case NOT_ONLINE -> 2;
			case NO_ANSWER, OFFLINE -> 4;
			default -> 3;
		};
	}
}
