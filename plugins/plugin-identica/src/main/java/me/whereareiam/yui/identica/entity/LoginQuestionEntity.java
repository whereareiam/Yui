package me.whereareiam.yui.identica.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.whereareiam.yui.identica.protocol.model.LoginQuestion;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

/**
 * A question whether a login is the member's, while the login waits: which instance of which network asked and the
 * direct message that asks. Its id is what the message's buttons carry.
 */
@Getter
@Entity
@Table(name = "identica_questions")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoginQuestionEntity {
	@Id
	@Column(length = 36)
	private @NotNull String id;

	@Column(nullable = false, length = 32)
	private @NotNull String network;

	@Column(name = "instance_name", nullable = false, length = 64)
	private @NotNull String instance;

	@Column(nullable = false, length = 128)
	private @NotNull String question;

	@Column(name = "user_id", nullable = false)
	private long userId;

	@Embedded
	private @NotNull AskedAccount account;

	@Column(name = "expires_at", nullable = false)
	private @NotNull Instant expiresAt;

	/**
	 * The direct message; {@code null} until it was sent.
	 */
	@Setter
	@Column(name = "message_id")
	private @Nullable Long messageId;

	/**
	 * @param network  the network
	 * @param instance the instance that asked and waits
	 * @param question what it asked
	 */
	public LoginQuestionEntity(@NotNull String network, @NotNull String instance, @NotNull LoginQuestion question) {
		this.id = UUID.randomUUID().toString();
		this.network = network;
		this.instance = instance;

		this.question = question.getQuestion();
		this.userId = question.getUser();
		this.account = new AskedAccount(question.getAccount().getId(), question.getAccount().getName());
		this.expiresAt = Instant.ofEpochMilli(question.getExpiresAt());
	}

	/**
	 * The account someone logs in to.
	 */
	@Getter
	@Embeddable
	@NoArgsConstructor(access = AccessLevel.PROTECTED)
	@AllArgsConstructor(access = AccessLevel.PRIVATE)
	public static class AskedAccount {
		@Column(name = "account_id", nullable = false, length = 64)
		private @NotNull String id;

		@Column(name = "account_name", nullable = false, length = 64)
		private @NotNull String name;
	}
}
