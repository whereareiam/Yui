---
title: Journeys and onboarding steps
description: Add a step to Onboarding's journey, shown on the one message every step edits.
---

A journey is a sequence of steps one member goes through, such as onboarding. Each step shows something, waits for the member and tells the journey what comes next. A plugin adds a step to another plugin's journey by naming it; the step goes when the plugin stops.

A step that asks one question, shortened:

```java
@Component
@RequiredArgsConstructor
@JourneyStep(journeyId = "onboarding", stepId = "badges")
public class BadgesStep implements JourneyStepDefinition<Object> {
	private final OnboardingService onboarding;
	private final JourneyService journeys;
	private final InteractionService interactions;

	@Override
	public @NotNull JourneyPolicyDecision evaluatePolicy(@NotNull JourneyStepContext<Object> context) {
		return badges.isEmpty() ? JourneyPolicyDecision.skip() : JourneyPolicyDecision.allow();
	}

	@Override
	public @NotNull JourneyInstruction onEnter(@NotNull JourneyStepContext<Object> context) {
		long member = context.getSession().getParticipantId();
		ComponentAttributes attributes = JourneyKeys.forSession(context.getSession().getId(), member);
		Button done = interactions.createButton(ButtonStyle.SUCCESS, "badges-done", label, attributes);
		onboarding.show(member, new MessageEditBuilder().setEmbeds(embed).setComponents(ActionRow.of(menu), ActionRow.of(done)).build());

		return JourneyInstruction.waitForSignal();
	}

	@Override
	public @NotNull JourneyInstruction onSignal(@NotNull JourneyStepContext<Object> context, @NotNull JourneySignal signal) {
		return signal.getType() == Signal.DONE ? JourneyInstruction.next() : JourneyInstruction.waitForSignal();
	}

	@ComponentListener("badges-done")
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

- The server decides whether, where and whom your step is asked, by [listing its id](../../running/onboarding/index.md#steps) in Onboarding's settings; name the id on your plugin's page. In a journey that does not decide the order itself, `order` of `@JourneyStep` places the step.
- `evaluatePolicy` skips the step when it has nothing to ask.
- A step that can be passed over has a button for it, labelled `onboarding.notNow(member)`, the same words in every step.
- `onEnter` shows the step and returns `waitForSignal()`; a click sends a signal, and `onSignal` answers `next()` to go on.
- A signal's type is a constant of the plugin's own enum implementing `JourneySignalType`; a step tells the signals it hears apart by comparing with those constants.
- `OnboardingService.show` puts the step's message on the onboarding message, the one message every step edits, so the member reads one message that changes rather than a pile of them.
- `JourneyKeys.forSession` gives the step's buttons and menus the session and makes them the member's alone: staff see the conversation too, and a click of theirs is refused before it reaches the listener (see [Buttons, menus and replies](../components/index.md#who-may-use-a-component)).

The plugin needs Onboarding: `dependencies.add("onboarding")` in `yuiPlugin { }`, and `compileOnly` of `me.whereareiam.yui:onboarding-api`. A plugin that also works without it lists it under `optionalDependencies` and marks the step, and every other bean that uses Onboarding's API, `@WithPlugin("onboarding")`. A journey outlives a restart of Yui: Yui keeps where each running journey stands in its database (its step, when it began and when the member last answered), and once every plugin is attached it asks the journey's `@JourneyConfiguration` to rebuild it, then enters it at its step again. A step of your plugin is entered once more, so it shows itself as it does the first time, and keeps in your plugin's own tables whatever a member chose on it. `JourneyService.position` reads where a member's journey stands. A request with the attribute `JourneyKeys.TIMEOUT_SECONDS` gives the member that long to answer, counted from their last answer: a [deadline](../scheduling/index.md) Yui keeps over a restart, after which it cancels the journey and publishes `JourneySessionTimeoutEvent`. A plugin that stops has its journeys put aside, and they resume when it starts again. A journey of your own comes back the same way when its configuration implements `resume`: it returns the request that starts the journey again from the position, its state rebuilt from what your plugin keeps, such as the member's conversation, which your plugin takes up with `ConversationService.resume` as it starts (see [Conversations](../conversations/index.md)). Without `resume`, the journey ends quietly at a restart.

## A step with several pages

A step that asks over several pages, as Interests asks a page for each group, hosts a [dialog](../dialogs/index.md#hosted-dialogs) on the onboarding message: Yui keeps which page the member is on and adds Back, Next and Done, the step saves each answer in its `save`, and its `done` signals that the step is done. End the dialog when the journey ends without it:

```java
public JourneyInstruction onEnter(JourneyStepContext<Object> context) {
	long member = context.getSession().getParticipantId();
	open.put(member, dialogs.host(message -> onboarding.show(member, message), user, new BadgesDialog(member, () -> done(context))));

	return JourneyInstruction.waitForSignal();
}

public void onJourneyCancelled(JourneyStepContext<Object> context) {
	DialogHandle handle = open.remove(context.getSession().getParticipantId());
	if (handle != null) handle.end();
}
```

The step is entered again after a restart, which ends every dialog, so it hosts its dialog again from the start with what the member chose already kept.

## Settings of a step

What a step needs to know from the server is written where it is listed, `- badges: { most: 3 }`, not in a file of your plugin. Read it with a class of your own:

```java
int most = onboarding.settings("badges", BadgesSettings.class).map(BadgesSettings::getMost).orElse(3);
```

Read it once as your plugin starts, so that a mistake stops the plugin with the place it is written at, and again whenever the step needs it, since `/yui reload` may change it.

## Asking a verified member again

A member who onboarded before your step existed never saw it. Offer the step once your plugin can tell who still has something to answer in it, usually as it starts:

```java
onboarding.offer("badges", member -> !badges.missing(member).isEmpty());
```

The server decides whether those members are asked, with `earlier-members` of the group that lists your step. If so, Onboarding asks each verified member once, together with the other steps offered as Yui starts. It records every step a member enters, in their onboarding or asked again, so nobody is asked a step twice, whether they answered or not.

No conversation opens with a member who has nothing to answer, and they do not count as asked. When your plugin learns that only later than its start, such as from an outside service, offer the step then.

`OnboardingService.ask(member, steps)` asks one member some steps again by hand. Either way the member is asked in the onboarding conversation and stays verified: only the named steps and Onboarding's closing text are taken, they are reminded but never meet the deadline, and nothing is posted to the audit trail. A member who is not verified onboards in full, your step among the others.

## A journey that decides its steps

A journey of your own may place, skip or redirect any of its steps, including those other plugins add, on its `@JourneyConfiguration`. `order(stepId, order)` gives each step its place, and `evaluatePolicy(stepId, context)` is asked before every step, ahead of the step's group and the step itself. The journey waits for its answer, so it may follow from conditions. Onboarding uses both for the steps its settings list:

```java
@Override
public int order(@NotNull String stepId, int order) {
	return settings.getSteps().contains(stepId) ? settings.getSteps().indexOf(stepId) : order;
}

@Override
public @NotNull CompletableFuture<JourneyPolicyDecision> evaluatePolicy(@NotNull String stepId, @NotNull JourneyStepContext<Object> context) {
	return checks.check(place(stepId), context.getSession().getParticipantId())
			.thenApply(verdict -> verdict.passed() ? JourneyPolicyDecision.allow() : JourneyPolicyDecision.skip());
}
```

`JourneyStepsChangedEvent` tells which steps the journey has once every plugin is attached, and again when a plugin that brings one is attached later.
