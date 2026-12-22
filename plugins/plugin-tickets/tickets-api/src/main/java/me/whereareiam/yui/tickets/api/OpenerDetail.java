package me.whereareiam.yui.tickets.api;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.model.Fluctlight;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Something another plugin knows about a ticket's opener that helps its helpers, such as the account they have at a
 * project. A plugin that names {@code tickets} among its dependencies declares a bean of it; Tickets shows it under
 * <b>Manage</b>, to the ticket's helpers alone, never to its openers.
 *
 * <pre>{@code
 * @Component
 * @WithPlugin("tickets")
 * public class LicenceDetail implements OpenerDetail {
 *     public Message name() {
 *         return MESSAGES.licence();
 *     }
 *
 *     public Optional<String> value(long opener, Fluctlight reader) {
 *         return licences.of(opener).map(Licence::getName);
 *     }
 * }
 * }</pre>
 */
public interface OpenerDetail {
	/**
	 * @return what the detail is, such as "Account"
	 */
	@NotNull Message name();

	/**
	 * Answers while a helper waits, so from what the plugin keeps rather than by asking a service.
	 *
	 * @param opener an opener of the ticket, by user id
	 * @param reader the helper who reads it, in whose language it is written
	 * @return the detail in one line of Discord's markdown; empty when there is nothing to tell of them
	 */
	@NotNull Optional<String> value(long opener, @NotNull Fluctlight reader);
}
