package me.whereareiam.yui.identica.protocol.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import me.whereareiam.yui.identica.protocol.CloseReason;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What a network tells Yui. A type Yui does not know is read as {@link Unknown}, since Identica may be newer; every time
 * is in Unix milliseconds, and a user is a Discord user's id.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type", defaultImpl = NetworkMessage.Unknown.class)
@JsonSubTypes({
		@JsonSubTypes.Type(value = LoginQuestion.class, name = "login.question"),
		@JsonSubTypes.Type(value = NetworkMessage.LoginClosed.class, name = "login.closed"),
		@JsonSubTypes.Type(value = LoginNotice.class, name = "login.notice"),
		@JsonSubTypes.Type(value = NetworkMessage.LinkCreated.class, name = "link.created"),
		@JsonSubTypes.Type(value = NetworkMessage.LinkRemoved.class, name = "link.removed"),
		@JsonSubTypes.Type(value = NetworkMessage.LinkDeclined.class, name = "link.declined"),
		@JsonSubTypes.Type(value = Result.class, name = "result")
})
public sealed interface NetworkMessage permits LoginQuestion, NetworkMessage.LoginClosed, LoginNotice, NetworkMessage.LinkCreated,
		NetworkMessage.LinkRemoved, NetworkMessage.LinkDeclined, Result, NetworkMessage.Unknown {
	/**
	 * A question that needs no answer from Discord any more.
	 */
	record LoginClosed(@JsonProperty(required = true) @NotNull String question, @Nullable CloseReason reason) implements NetworkMessage {
	}

	record LinkCreated(
			@JsonProperty(required = true) long user,
			@JsonProperty(required = true) @NotNull Account account
	) implements NetworkMessage {
	}

	record LinkRemoved(
			@JsonProperty(required = true) long user,
			@JsonProperty(required = true) @NotNull Account account
	) implements NetworkMessage {
	}

	/**
	 * The player said in the game that the Discord account is not theirs.
	 */
	record LinkDeclined(
			@JsonProperty(required = true) long user,
			@JsonProperty(required = true) @NotNull Account account
	) implements NetworkMessage {
	}

	/**
	 * A message of a type this version of Yui does not know.
	 */
	record Unknown() implements NetworkMessage {
	}
}
