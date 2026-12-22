package me.whereareiam.yui.common.service;

import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Key;
import me.whereareiam.yui.api.model.PayloadButton;
import me.whereareiam.yui.common.server.ServerEvents;
import me.whereareiam.yui.common.service.interaction.ComponentAccess;
import me.whereareiam.yui.common.service.interaction.ComponentBindings;
import me.whereareiam.yui.common.service.interaction.ComponentCreation;
import me.whereareiam.yui.common.service.interaction.InteractionHandlers;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultInteractionServiceTest {
	private static final Key<String> TEST_KEY = Key.of("test.attribute", String.class);

	@Mock
	private ServerEvents events;

	private DefaultInteractionService interactions;

	@BeforeEach
	void setUp() {
		ComponentBindings bindings = new ComponentBindings();
		InteractionHandlers handlers = new InteractionHandlers(new ComponentAccess(bindings, new RecordingReplies()));
		interactions = new DefaultInteractionService(events, handlers, bindings, new ComponentCreation(bindings));
	}

	@Test
	void storesAttributesForButtons() {
		ComponentAttributes attributes = ComponentAttributes.builder()
				.put(TEST_KEY, "value")
				.build();
		Button button = interactions.createButton(ButtonStyle.PRIMARY, "test:action", "Click", attributes);

		GenericComponentInteractionCreateEvent event = mock(GenericComponentInteractionCreateEvent.class);
		when(event.getComponentId()).thenReturn(button.getCustomId());

		assertEquals("value", interactions.getAttributes(event).get(TEST_KEY).orElse(null));
	}

	@Test
	void unbindsByAttributeValue() {
		ComponentAttributes first = ComponentAttributes.builder()
				.put(TEST_KEY, "first")
				.build();
		ComponentAttributes second = ComponentAttributes.builder()
				.put(TEST_KEY, "second")
				.build();
		Button firstButton = interactions.createButton(ButtonStyle.PRIMARY, "test:action", "First", first);
		Button secondButton = interactions.createButton(ButtonStyle.PRIMARY, "test:action", "Second", second);

		GenericComponentInteractionCreateEvent firstEvent = mock(GenericComponentInteractionCreateEvent.class);
		when(firstEvent.getComponentId()).thenReturn(firstButton.getCustomId());

		GenericComponentInteractionCreateEvent secondEvent = mock(GenericComponentInteractionCreateEvent.class);
		when(secondEvent.getComponentId()).thenReturn(secondButton.getCustomId());

		interactions.unbindAllByAttribute(TEST_KEY, "first");

		assertTrue(interactions.getAttributes(firstEvent).isEmpty());
		assertEquals("second", interactions.getAttributes(secondEvent).get(TEST_KEY).orElse(null));
	}

	@Test
	void unregisterRemovesAttributeBindings() {
		ComponentAttributes attributes = ComponentAttributes.builder()
				.put(TEST_KEY, "value")
				.build();
		String componentId = "plugin:test|1";
		interactions.bindAttributes(componentId, attributes);

		GenericComponentInteractionCreateEvent event = mock(GenericComponentInteractionCreateEvent.class);
		when(event.getComponentId()).thenReturn(componentId);

		interactions.unregister("plugin");

		assertTrue(interactions.getAttributes(event).isEmpty());
	}

	@Test
	void payloadButtonsCarryTheirOwnPayloads() {
		PayloadButton first = interactions.createButton(ButtonStyle.PRIMARY, "test:pick", "First", "one");
		PayloadButton second = interactions.createButton(ButtonStyle.PRIMARY, "test:pick", "Second", "two");

		GenericComponentInteractionCreateEvent event = mock(GenericComponentInteractionCreateEvent.class);
		when(event.getComponentId()).thenReturn(second.getButton().getCustomId());

		assertNotEquals(first.getButton().getCustomId(), second.getButton().getCustomId());
		assertEquals("two", interactions.getPayload(event));
	}

	@Test
	void linkButtonsCarryNoPayload() {
		assertThrows(IllegalArgumentException.class,
				() -> interactions.createButton(ButtonStyle.LINK, "test:pick", "Link", "payload"));
	}
}
