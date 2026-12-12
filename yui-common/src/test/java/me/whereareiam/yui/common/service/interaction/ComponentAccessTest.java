package me.whereareiam.yui.common.service.interaction;

import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.api.model.ComponentAttributes;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A component for one user reaches its listener only when they use it; anyone else reads the one refusal.
 */
class ComponentAccessTest {
	private static final String COMPONENT = "yui:test|1";

	private final ComponentBindings bindings = new ComponentBindings();
	private final RecordingReplies replies = new RecordingReplies();
	private final ComponentAccess access = new ComponentAccess(bindings, replies);

	@Test
	void aComponentForAnyone_AdmitsEveryone() {
		assertTrue(access.admits(usedBy(7L)));
		assertTrue(replies.recorded().isEmpty());
	}

	@Test
	void aComponentForOneUser_AdmitsThem() {
		bindings.bind(COMPONENT, ComponentAttributes.builder().onlyFor(42L).build());

		assertTrue(access.admits(usedBy(42L)));
		assertTrue(replies.recorded().isEmpty());
	}

	@Test
	void aComponentForOneUser_RefusesAnyoneElse() {
		bindings.bind(COMPONENT, ComponentAttributes.builder().onlyFor(42L).build());

		assertFalse(access.admits(usedBy(7L)));
		assertEquals(List.of("warning interactions.refused"), replies.recorded());
	}

	private static ButtonInteractionEvent usedBy(long id) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(id);
		ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
		when(event.getUser()).thenReturn(user);
		when(event.getComponentId()).thenReturn(COMPONENT);

		return event;
	}
}
