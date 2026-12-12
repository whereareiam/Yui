package me.whereareiam.yui.api.persistence.core;

import me.whereareiam.yui.api.model.PanelMessage;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * Keeps the message each kept panel stands in, so Yui edits it in place rather than posting it again after a restart,
 * and finds the panel again from the message a control is under.
 */
public interface PanelPersistence {
	/**
	 * @param panel a panel's id
	 * @return the message it stands in, while Yui remembers one
	 */
	@NotNull Optional<PanelMessage> message(@NotNull String panel);

	/**
	 * @param message a message, by id
	 * @return the panel's message it is, if it is one
	 */
	@NotNull Optional<PanelMessage> byMessage(long message);

	/**
	 * @return the messages of every panel Yui remembers, kept now or not
	 */
	@NotNull List<PanelMessage> all();

	/**
	 * @param message the message a panel stands in now, replacing the one it stood in before
	 */
	void save(@NotNull PanelMessage message);

	/**
	 * Forgets a panel's message, once it is deleted.
	 *
	 * @param panel the panel's id
	 */
	void forget(@NotNull String panel);
}
