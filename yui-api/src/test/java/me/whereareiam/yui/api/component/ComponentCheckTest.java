package me.whereareiam.yui.api.component;

import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ComponentCheckTest {
	@Test
	void user_AllowsThatUserAlone() {
		ComponentCheck check = ComponentCheck.user(42L);

		assertTrue(check.allows(usedBy(42L)));
		assertFalse(check.allows(usedBy(7L)));
	}

	private static GenericComponentInteractionCreateEvent usedBy(long id) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(id);
		GenericComponentInteractionCreateEvent event = mock(GenericComponentInteractionCreateEvent.class);
		when(event.getUser()).thenReturn(user);

		return event;
	}
}
