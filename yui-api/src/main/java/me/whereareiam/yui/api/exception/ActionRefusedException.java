package me.whereareiam.yui.api.exception;

import lombok.Getter;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

/**
 * An action declines what the member asked, for a reason of its own, such as a ticket of theirs being open already.
 * Yui answers it with the reason in a reply only the member sees.
 *
 * <pre>{@code
 * if (open.isPresent()) throw new ActionRefusedException(MESSAGES.open().already());
 * }</pre>
 */
@Getter
public class ActionRefusedException extends RuntimeException {
	private final transient @NotNull Message reason;

	/**
	 * @param reason what the member reads
	 */
	public ActionRefusedException(@NotNull Message reason) {
		super("Refused: " + reason.getKey());
		this.reason = reason;
	}
}
