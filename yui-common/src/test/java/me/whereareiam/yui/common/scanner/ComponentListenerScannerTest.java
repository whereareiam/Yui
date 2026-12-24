package me.whereareiam.yui.common.scanner;

import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.common.server.ServerEvents;
import me.whereareiam.yui.common.service.DefaultInteractionService;
import me.whereareiam.yui.common.service.interaction.ComponentAccess;
import me.whereareiam.yui.common.service.interaction.ComponentBindings;
import me.whereareiam.yui.common.service.interaction.ComponentCreation;
import me.whereareiam.yui.common.service.interaction.InteractionHandlers;
import me.whereareiam.yui.installation.api.DirectMessages;
import me.whereareiam.yui.installation.api.model.Server;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.hooks.EventListener;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ComponentListenerScannerTest {
	private static final long MEMBER = 42L;
	private static final Server SERVER = Server.builder().id(1).name("test").files(ConfigPath.of(Path.of("."))).data(Path.of(".")).build();

	private final ServerEvents events = new ServerEvents(mock(JDA.class), SERVER, new NoDirectMessages()) {
		@Override
		public void attach(@NotNull EventListener listener) {
			dispatcher = (ListenerAdapter) listener;
		}
	};
	private final User user = mock(User.class);
	private ListenerAdapter dispatcher;
	private ComponentListenerScanner scanner;

	@BeforeEach
	void setUp() {
		ComponentBindings bindings = new ComponentBindings();
		InteractionHandlers handlers = new InteractionHandlers(new ComponentAccess(bindings, new RecordingReplies()));
		DefaultInteractionService interactions = new DefaultInteractionService(events, handlers, bindings, new ComponentCreation(bindings));
		interactions.afterPropertiesSet();

		when(user.getIdLong()).thenReturn(MEMBER);
		Fluctlight fluctlight = Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build();
		InMemoryFluctlightService fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
		fluctlights.put(fluctlight);
		scanner = new ComponentListenerScanner(interactions, new GenericApplicationContext(), fluctlights);
	}

	@Test
	void scan_RegistersAListenerTakingTheEvent() {
		Listeners listeners = scan(Listeners.class);

		click("test:press");

		assertEquals(List.of("press"), listeners.calls);
	}

	@Test
	void scan_HandsAListenerTheMembersFluctlight() {
		Listeners listeners = scan(Listeners.class);

		click("test:member");

		assertEquals(List.of("member " + MEMBER), listeners.calls);
	}

	@Test
	void scan_KeepsAFailingListenerFromTheCaller() {
		scan(Listeners.class);

		assertDoesNotThrow(() -> click("test:fails"));
	}

	@Test
	void scan_RefusesAListenerThatIsNotPublic() {
		GenericApplicationContext context = new GenericApplicationContext();
		context.registerBean(HiddenListener.class);
		context.refresh();

		assertThrows(IllegalStateException.class, () -> scanner.scan(context));
	}

	private <L> L scan(Class<L> type) {
		GenericApplicationContext context = new GenericApplicationContext();
		context.registerBean(type);
		context.refresh();
		scanner.scan(context);

		return context.getBean(type);
	}

	private void click(String componentId) {
		ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
		when(event.getComponentId()).thenReturn(componentId);
		when(event.getUser()).thenReturn(user);

		dispatcher.onGenericComponentInteractionCreate(event);
	}

	public static class Listeners {
		private final List<String> calls = new ArrayList<>();

		@ComponentListener("test:press")
		public void onPress(ButtonInteractionEvent event) {
			calls.add("press");
		}

		@ComponentListener("test:member")
		public void onMember(Fluctlight fluctlight, ButtonInteractionEvent event) {
			calls.add("member " + fluctlight.getId());
		}

		@ComponentListener("test:fails")
		public void onFails(ButtonInteractionEvent event) {
			throw new IllegalStateException("The listener fails");
		}
	}

	public static class HiddenListener {
		@ComponentListener("test:hidden")
		void onHidden(ButtonInteractionEvent event) {
			// never registered
		}
	}

	private static final class NoDirectMessages implements DirectMessages {
		@Override
		public void give(long channel, @NotNull Server server) {
		}

		@Override
		public boolean belongs(long channel, @NotNull Server server) {
			return false;
		}

		@Override
		public void giveNote(long message, @NotNull Server server) {
		}

		@Override
		public boolean belongs(long channel, long message, @NotNull Server server) {
			return false;
		}
	}
}
