package me.whereareiam.yui.common.server;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.installation.api.DirectMessages;
import me.whereareiam.yui.installation.api.model.Server;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.GenericEvent;
import net.dv8tion.jda.api.hooks.EventListener;
import net.dv8tion.jda.api.hooks.IEventManager;
import net.dv8tion.jda.api.hooks.InterfacedEventManager;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

/**
 * Discord's events, as one server gets them. Yui has one connection for every server it is in, so a listener is never
 * attached to that connection but here, and hears only what happens in its own server, in the direct messages that
 * belong to it, and what concerns no server at all, such as the connection. A listener that throws is logged by JDA's
 * event manager, and the others still hear the event.
 */
@Component
@RequiredArgsConstructor
public class ServerEvents implements InitializingBean, DisposableBean {
	private final @NotNull JDA jda;
	private final @NotNull Server server;
	private final @NotNull DirectMessages directMessages;
	private final IEventManager listeners = new InterfacedEventManager();
	private final EventListener connection = this::onEvent;

	@Override
	public void afterPropertiesSet() {
		jda.addEventListener(connection);
	}

	@Override
	public void destroy() {
		jda.removeEventListener(connection);
	}

	/**
	 * @param listener hears the server's events from now on
	 */
	public void attach(@NotNull EventListener listener) {
		listeners.register(listener);
	}

	/**
	 * @param listener hears them no longer
	 */
	public void detach(@NotNull EventListener listener) {
		listeners.unregister(listener);
	}

	void onEvent(@NotNull GenericEvent event) {
		if (concerns(event)) listeners.handle(event);
	}

	private boolean concerns(GenericEvent event) {
		Guild guild = EventOrigin.guild(event);
		if (guild != null) return guild.getIdLong() == server.getId();

		Long directMessage = EventOrigin.directMessage(event);

		if (directMessage == null) return true;

		Long usedUnder = EventOrigin.usedUnder(event);

		return usedUnder == null ? directMessages.belongs(directMessage, server) : directMessages.belongs(directMessage, usedUnder, server);
	}
}
