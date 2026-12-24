package me.whereareiam.yui.identica.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import org.jetbrains.annotations.NotNull;

/**
 * {@code embeds} of {@code settings.yml}: the embed each message is drawn with, one of {@code style/embeds.yml} by name
 * or one written in place. The texts of {@code messages/} are shown where the embed has none of its own.
 *
 * <pre>{@code
 * embeds:
 *   account: { overview: primary, blocked: error, password: warning }
 *   login: { question: my-login, confirmed: success, refused: error }
 * }</pre>
 */
@Getter
public class MessageEmbeds {
	private final @NotNull Account account;
	private final @NotNull Login login;

	public MessageEmbeds() {
		this(new Account(), new Login());
	}

	@JsonCreator
	public MessageEmbeds(
			@JsonProperty("account") @NotNull Account account,
			@JsonProperty("login") @NotNull Login login
	) {
		this.account = account;
		this.login = login;
	}

	/**
	 * The messages about a member's account.
	 */
	@Getter
	public static class Account {
		/**
		 * How the account stands.
		 */
		private final @NotNull Embed overview;

		/**
		 * The same while it is blocked, and what a direct message says once the member blocked it there.
		 */
		private final @NotNull Embed blocked;

		/**
		 * The code for a new password.
		 */
		private final @NotNull Embed password;

		public Account() {
			this(Embed.of("primary"), Embed.of("error"), Embed.of("warning"));
		}

		@JsonCreator
		public Account(
				@JsonProperty("overview") @NotNull Embed overview,
				@JsonProperty("blocked") @NotNull Embed blocked,
				@JsonProperty("password") @NotNull Embed password
		) {
			this.overview = overview;
			this.blocked = blocked;
			this.password = password;
		}
	}

	/**
	 * The direct messages about a login that waits for its member.
	 */
	@Getter
	public static class Login {
		/**
		 * Whether the login is the member's.
		 */
		private final @NotNull Embed question;

		/**
		 * What the question shows once the member let the login in.
		 */
		private final @NotNull Embed confirmed;

		/**
		 * What the question shows once the member refused the login.
		 */
		private final @NotNull Embed refused;

		public Login() {
			this(Embed.of("warning"), Embed.of("success"), Embed.of("error"));
		}

		@JsonCreator
		public Login(
				@JsonProperty("question") @NotNull Embed question,
				@JsonProperty("confirmed") @NotNull Embed confirmed,
				@JsonProperty("refused") @NotNull Embed refused
		) {
			this.question = question;
			this.confirmed = confirmed;
			this.refused = refused;
		}
	}
}
