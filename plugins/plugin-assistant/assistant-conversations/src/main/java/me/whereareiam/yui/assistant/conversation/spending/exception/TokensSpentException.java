package me.whereareiam.yui.assistant.conversation.spending.exception;

/**
 * A request was refused, since the run's tokens are spent.
 */
public class TokensSpentException extends RuntimeException {
	/**
	 * Creates the exception.
	 *
	 * @param most the most tokens the run may spend
	 */
	public TokensSpentException(long most) {
		super("The run's " + most + " tokens are spent");
	}
}
