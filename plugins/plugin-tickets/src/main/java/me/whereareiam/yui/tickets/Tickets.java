package me.whereareiam.yui.tickets;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.persistence.Tables;
import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import me.whereareiam.yui.tickets.ticket.TopicSuggestions;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Tickets, a plugin of Yui: a member opens a ticket with {@code /ticket} or a button, about a topic suggested where they
 * ask, and gets a private thread with the topic's helpers, who answer, claim, move and close it. Its folder
 * {@code plugins/tickets/} holds {@code topics.yml}, {@code settings.yml}, {@code commands.yml} and
 * {@code messages/<locale>/}. Open tickets outlive a restart and a stop of the plugin.
 */
@Plugin
@Tables
@RequiredArgsConstructor
public class Tickets implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "tickets";

	private final ObjectProvider<TopicSuggestions> suggestions;
	private final ObjectProvider<TicketConversations> tickets;

	@Override
	public void enable(ExtensionContext context) {
		suggestions.getObject().bind();
		tickets.getObject().resume();
	}
}
