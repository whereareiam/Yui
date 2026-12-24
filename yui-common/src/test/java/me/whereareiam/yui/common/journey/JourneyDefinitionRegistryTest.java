package me.whereareiam.yui.common.journey;

import me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition;
import me.whereareiam.yui.api.journey.definition.descriptor.model.JourneyStepDescriptor;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
class JourneyDefinitionRegistryTest {
	@Mock
	private ApplicationContext context;

	@Test
	void duplicateStepRegistrationThrows() {
		JourneyDefinitionRegistry registry = new JourneyDefinitionRegistry();

		JourneyStepDefinition<Object> first = _ -> JourneyInstruction.waitForSignal();
		JourneyStepDefinition<Object> second = _ -> JourneyInstruction.waitForSignal();

		registry.registerStep(context, "onboarding", new JourneyStepDescriptor<>("welcome", first, "", 10));
		JourneyStepDescriptor<Object> duplicate = new JourneyStepDescriptor<>("welcome", second, "", 10);

		assertThrows(IllegalStateException.class, () -> registry.registerStep(context, "onboarding", duplicate));
	}

	@Test
	void unknownGroupReferenceThrowsWhenLoadingDefinition() {
		JourneyDefinitionRegistry registry = new JourneyDefinitionRegistry();

		JourneyStepDefinition<Object> additional = _ -> JourneyInstruction.waitForSignal();
		registry.registerStep(context, "onboarding", new JourneyStepDescriptor<>("additional", additional, "languages", 20));

		assertThrows(IllegalStateException.class, () -> registry.get("onboarding"));
	}

	@Test
	void theConfiguration_PlacesTheSteps_AsItSaysEachTime() {
		JourneyDefinitionRegistry registry = new JourneyDefinitionRegistry();
		JourneyStepDefinition<Object> step = _ -> JourneyInstruction.waitForSignal();
		List<String> order = new ArrayList<>(List.of("two", "one"));
		registry.registerStep(context, "tour", new JourneyStepDescriptor<>("one", step, "", 10));
		registry.registerStep(context, "tour", new JourneyStepDescriptor<>("two", step, "", 20));
		registry.registerConfiguration(context, "tour", new JourneyConfigurationDefinition() {
			@Override
			public int order(@NotNull String stepId, int registered) {
				return order.indexOf(stepId);
			}
		});

		assertEquals("two", registry.get("tour").orElseThrow().nextStepIdAfter(null));

		order.addFirst(order.removeLast());

		assertEquals("one", registry.get("tour").orElseThrow().nextStepIdAfter(null));
	}
}
