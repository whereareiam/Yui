package me.whereareiam.yui.identica.protocol.model;

import lombok.Builder;
import lombok.NonNull;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import org.jetbrains.annotations.Nullable;

/**
 * Someone logs in with the account's password and waits for the member's answer. It cannot be read without the fields
 * that are never null.
 */
@Value
@Builder
@Jacksonized
public class LoginQuestion implements NetworkMessage {
	@NonNull String question;
	@NonNull Long user;
	@NonNull Account account;
	@Nullable String address;
	long askedAt;
	long expiresAt;
}
