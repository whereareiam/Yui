package me.whereareiam.yui.identica.protocol.model;

import lombok.Builder;
import lombok.NonNull;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import org.jetbrains.annotations.Nullable;

/**
 * The account logged in without a question. It cannot be read without the fields that are never null.
 */
@Value
@Builder
@Jacksonized
public class LoginNotice implements NetworkMessage {
	@NonNull Long user;
	@NonNull Account account;
	@Nullable String address;
	boolean newAddress;
	long at;
}
