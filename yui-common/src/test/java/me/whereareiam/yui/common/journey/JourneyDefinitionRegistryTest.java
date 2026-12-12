package me.whereareiam.yui.common.journey;

import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.model.journey.JourneyInstruction;
import me.whereareiam.yui.api.model.journey.definition.descriptor.JourneyStepDescriptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;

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
}
