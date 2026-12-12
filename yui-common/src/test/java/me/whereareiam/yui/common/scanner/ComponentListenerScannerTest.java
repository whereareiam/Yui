package me.whereareiam.yui.common.scanner;

import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.common.service.DefaultInteractionService;
import me.whereareiam.yui.common.service.interaction.ComponentAccess;
import me.whereareiam.yui.common.service.interaction.ComponentBindings;
import me.whereareiam.yui.common.service.interaction.ComponentCreation;
import me.whereareiam.yui.common.service.interaction.InteractionHandlers;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.support.GenericApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ComponentListenerScannerTest {
	private static final long MEMBER = 42L;

	private final JDA jda = mock(JDA.class);
	private final User user = mock(User.class);
	private ListenerAdapter dispatcher;
	private ComponentListenerScanner scanner;

	@BeforeEach
	void setUp() {
		ComponentBindings bindings = new ComponentBindings();
		InteractionHandlers handlers = new InteractionHandlers(new ComponentAccess(bindings, new RecordingReplies()));
		DefaultInteractionService interactions = new DefaultInteractionService(jda, handlers, bindings, new ComponentCreation(bindings));
		interactions.afterPropertiesSet();

		ArgumentCaptor<ListenerAdapter> listener = ArgumentCaptor.forClass(ListenerAdapter.class);
		verify(jda).addEventListener(listener.capture());
		dispatcher = listener.getValue();

		when(user.getIdLong()).thenReturn(MEMBER);
		Fluctlight fluctlight = Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build();
		scanner = new ComponentListenerScanner(interactions, new GenericApplicationContext(), new OneMember(fluctlight));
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

	/** A Fluctlight service that knows one member and changes nothing. */
	private record OneMember(Fluctlight fluctlight) implements FluctlightService {
		@Override
		public @NotNull Optional<Fluctlight> get(long userId) {
			return userId == fluctlight.getId() ? Optional.of(fluctlight) : Optional.empty();
		}

		@Override
		public @NotNull Fluctlight changePrimaryLanguage(@NotNull Fluctlight fluctlight, @NotNull DiscordLocale language) {
			throw new UnsupportedOperationException();
		}

		@Override
		public @NotNull Fluctlight addAdditionalLanguage(@NotNull Fluctlight fluctlight, @NotNull DiscordLocale language) {
			throw new UnsupportedOperationException();
		}

		@Override
		public @NotNull Fluctlight removeAdditionalLanguage(@NotNull Fluctlight fluctlight, @NotNull DiscordLocale language) {
			throw new UnsupportedOperationException();
		}

		@Override
		public @NotNull Fluctlight clear(@NotNull Fluctlight fluctlight) {
			throw new UnsupportedOperationException();
		}
	}
}
