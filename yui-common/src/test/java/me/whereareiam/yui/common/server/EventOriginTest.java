package me.whereareiam.yui.common.server;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.GenericEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

/**
 * Goes over every event JDA hands a listener, so one that a new version of JDA adds, or gives a server, cannot reach
 * the listeners of every server unnoticed.
 */
class EventOriginTest {
	private static final Guild GUILD = mock(Guild.class);

	@ParameterizedTest
	@MethodSource("eventsOfAServer")
	void anEventThatNamesItsServer_IsThatServers(Class<? extends GenericEvent> type) {
		GenericEvent event = mock(type, withSettings().defaultAnswer(call -> {
			Class<?> result = call.getMethod().getReturnType();
			if (result == Guild.class) return GUILD;
			if (result == boolean.class) return true;

			return RETURNS_DEEP_STUBS.answer(call);
		}));

		assertSame(GUILD, EventOrigin.guild(event));
	}

	@Test
	void thereAreEventsToGoOver() {
		assertTrue(eventsOfAServer().count() > 100);
	}

	private static Stream<Class<? extends GenericEvent>> eventsOfAServer() {
		return Arrays.stream(ListenerAdapter.class.getMethods())
				.filter(method -> method.getName().startsWith("on") && method.getParameterCount() == 1)
				.map(method -> method.getParameterTypes()[0])
				.filter(GenericEvent.class::isAssignableFrom)
				.<Class<? extends GenericEvent>>map(type -> type.asSubclass(GenericEvent.class))
				.filter(type -> Arrays.stream(type.getMethods()).map(Method::getName).anyMatch("getGuild"::equals))
				.distinct();
	}
}
