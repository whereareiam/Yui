package me.whereareiam.yui.identica.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import me.whereareiam.yui.identica.protocol.model.Account;
import me.whereareiam.yui.identica.protocol.model.Link;
import org.jetbrains.annotations.NotNull;

/**
 * {@code actions} of {@code messages/<locale>.yml}: the labels of the actions Identica offers for the buttons of panels.
 */
@Messages("identica.actions")
public interface ActionMessages {
	@NotNull Link link();

	@NotNull Account account();

	/**
	 * {@code identica:link}: asks for the code of the game.
	 */
	interface Link {
		@Default("Link account")
		@NotNull Message label();
	}

	/**
	 * {@code identica:account}: the member's account.
	 */
	interface Account {
		@Default("My account")
		@NotNull Message label();
	}
}
