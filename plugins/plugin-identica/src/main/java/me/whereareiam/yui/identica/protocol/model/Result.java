package me.whereareiam.yui.identica.protocol.model;

import lombok.Builder;
import lombok.NonNull;
import lombok.Singular;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import me.whereareiam.yui.identica.protocol.BotRequest;
import me.whereareiam.yui.identica.protocol.ResultStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The answer to a {@link BotRequest}, by its id; which of the other fields it has depends on the request.
 */
@Value
@Builder(toBuilder = true)
@Jacksonized
public class Result implements NetworkMessage {
	@NonNull String request;
	@Nullable ResultStatus status;
	@Nullable Account account;
	/**
	 * The accounts of the member who asks, each as it stands.
	 */
	@Singular(value = "accountState", ignoreNullCollections = true)
	@NotNull List<AccountState> accounts;
	@Nullable String code;
	long expiresAt;
	boolean needsRecoveryCode;
	@Singular(ignoreNullCollections = true)
	@NotNull List<Link> links;
	@Nullable String next;

	/**
	 * @param status how a request ended that no network answered
	 * @return a result of the status alone
	 */
	public static @NotNull Result of(@NotNull ResultStatus status) {
		return builder().request("").status(status).build();
	}

	public @NotNull ResultStatus getStatus() {
		return status == null ? ResultStatus.FAILED : status;
	}

	// The code is shown to its member alone, so it stays out of whatever writes a result down.
	@Override
	public @NotNull String toString() {
		return "Result[" + request + " " + getStatus() + "]";
	}
}
