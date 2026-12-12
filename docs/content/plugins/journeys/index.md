---
title: Journeys and onboarding steps
description: Add a step to Onboarding's journey, shown on the one message every step edits.
---

A journey is a sequence of steps one member goes through, such as onboarding. Each step shows something, waits for the member and tells the journey what comes next. A plugin adds a step to another plugin's journey by naming it; the step goes when the plugin stops.

Interests' topics step, shortened:

```java
@Component
@RequiredArgsConstructor
@JourneyStep(journeyId = "onboarding", stepId = "topics", order = 30)
public class TopicsStep implements JourneyStepDefinition<Object> {
	private final OnboardingService onboarding;
	private final JourneyService journeys;
	private final InteractionService interactions;

	@Override
	public @NotNull JourneyPolicyDecision evaluatePolicy(@NotNull JourneyStepContext<Object> context) {
		return topics.isEmpty() ? JourneyPolicyDecision.skip() : JourneyPolicyDecision.allow();
	}

	@Override
	public @NotNull JourneyInstruction onEnter(@NotNull JourneyStepContext<Object> context) {
		long member = context.getSession().getParticipantId();
		ComponentAttributes attributes = JourneyKeys.forSession(context.getSession().getId(), member);
		Button done = interactions.createButton(ButtonStyle.SUCCESS, "topics-done", label, attributes);
		onboarding.show(member, embed, List.of(ActionRow.of(menu), ActionRow.of(done)));

		return JourneyInstruction.waitForSignal();
	}

	@Override
	public @NotNull JourneyInstruction onSignal(@NotNull JourneyStepContext<Object> context, @NotNull JourneySignal signal) {
		return signal.getType() == Signal.DONE ? JourneyInstruction.next() : JourneyInstruction.waitForSignal();
	}

	@ComponentListener("topics-done")
	public void onDone(@NotNull ButtonInteractionEvent event) {
		event.deferEdit().queue();
		String session = interactions.getAttributes(event).get(JourneyKeys.SESSION_ID).orElse(null);
		journeys.findSession(session, Object.class)
				.ifPresent(found -> journeys.signal(found.getId(), Object.class, JourneySignal.of(Signal.DONE)));
	}

	private enum Signal implements JourneySignalType {
		DONE
	}
}
```

- `order` places the step: Onboarding's welcome is 10, languages 20, end 999; Interests uses 30, Arcadeya's products 40.
- `evaluatePolicy` skips the step when it has nothing to ask.
- `onEnter` shows the step and returns `waitForSignal()`; a click sends a signal, and `onSignal` answers `next()` to go on.
- A signal's type is a constant of the plugin's own enum implementing `JourneySignalType`; a step tells the signals it hears apart by comparing with those constants.
- `OnboardingService.show` puts the step on the onboarding message, the one message every step edits, so the member reads one message that changes rather than a pile of them.
- `JourneyKeys.forSession` gives the step's buttons and menus the session and makes them the member's alone: staff see the conversation too, and a click of theirs is refused before it reaches the listener (see [Buttons, menus and replies](../components/index.md#who-may-use-a-component)).

The plugin needs Onboarding: `dependencies.add("onboarding")` in `yuiPlugin { }`, and `compileOnly` of `me.whereareiam.yui:onboarding-api`. A journey outlives a restart of Yui: Yui keeps where each running journey stands in its database (its step, when it began and when the member last answered), and once every plugin is attached it asks the journey's `@JourneyConfiguration` to rebuild it, then enters it at its step again. A step of your plugin is entered once more, so it shows itself as it does the first time, and keeps in your plugin's own tables whatever a member chose on it. `JourneyService.position` reads where a member's journey stands. A request with the attribute `JourneyKeys.TIMEOUT_SECONDS` gives the member that long to answer, counted from their last answer: a [deadline](../scheduling/index.md) Yui keeps over a restart, after which it cancels the journey and publishes `JourneySessionTimeoutEvent`. A plugin that stops has its journeys put aside, and they resume when it starts again. A journey of your own comes back the same way when its configuration implements `resume`: it returns the request that starts the journey again from the position, its state rebuilt from what your plugin keeps, such as the member's conversation, which your plugin takes up with `ConversationService.resume` as it starts (see [Conversations](../conversations/index.md)). Without `resume`, the journey ends quietly at a restart.
