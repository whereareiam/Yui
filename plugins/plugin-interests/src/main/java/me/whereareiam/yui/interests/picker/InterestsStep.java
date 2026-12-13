package me.whereareiam.yui.interests.picker;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.journey.JourneyStep;
import me.whereareiam.yui.api.dialog.DialogHandle;
import me.whereareiam.yui.api.journey.JourneyService;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.journey.JourneyInstruction;
import me.whereareiam.yui.api.model.journey.JourneyPolicyDecision;
import me.whereareiam.yui.api.model.journey.JourneySignal;
import me.whereareiam.yui.api.model.journey.JourneyStepContext;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.type.journey.JourneySignalType;
import me.whereareiam.yui.interests.model.Groups;
import me.whereareiam.yui.interests.service.ItemPicks;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A step of onboarding, after the languages: the {@link Picker} on the onboarding message, a page for each group shown
 * to the member, in order, each pick saved at once; Done on the last goes on. Skipped while {@code groups/} has none; a
 * member to whom none is shown goes on at once. Entered again after a restart, it starts on the first group, the
 * member's picks kept.
 */
@Component
@RequiredArgsConstructor
@JourneyStep(journeyId = InterestsStep.JOURNEY, stepId = InterestsStep.ID, order = 30)
public class InterestsStep implements JourneyStepDefinition<Object> {
	/**
	 * Onboarding's journey, which the step joins.
	 */
	public static final String JOURNEY = "onboarding";

	/**
	 * The step's id, which Onboarding is asked for earlier members.
	 */
	public static final String ID = "interests";

	private final ObjectProvider<Groups> groups;
	private final OnboardingService onboarding;
	private final FluctlightService fluctlights;
	private final JourneyService journeys;
	private final ItemPicks picks;
	private final Picker picker;
	private final Map<Long, DialogHandle> open = new ConcurrentHashMap<>();

	@Override
	public @NotNull JourneyPolicyDecision evaluatePolicy(@NotNull JourneyStepContext<Object> context) {
		return groups.getObject().all().isEmpty() ? JourneyPolicyDecision.skip() : JourneyPolicyDecision.allow();
	}

	@Override
	public @NotNull JourneyInstruction onEnter(@NotNull JourneyStepContext<Object> context) {
		long member = context.getSession().getParticipantId();
		String session = context.getSession().getId();
		picks.shownGroups(member).thenAccept(shown -> {
			Fluctlight fluctlight = fluctlights.get(member).orElse(null);
			if (shown.isEmpty() || fluctlight == null) {
				done(member, session);
				return;
			}

			end(member);
			open.put(member, picker.open(message -> onboarding.show(member, message), fluctlight, groups.getObject().ids(), shown,
					state -> finished(member, session)));
		});

		return JourneyInstruction.waitForSignal();
	}

	@Override
	public @NotNull JourneyInstruction onSignal(@NotNull JourneyStepContext<Object> context, @NotNull JourneySignal signal) {
		return signal.getType() == Signal.DONE ? JourneyInstruction.next() : JourneyInstruction.waitForSignal();
	}

	@Override
	public void onJourneyCompleted(@NotNull JourneyStepContext<Object> context) {
		end(context.getSession().getParticipantId());
	}

	@Override
	public void onJourneyCancelled(@NotNull JourneyStepContext<Object> context) {
		end(context.getSession().getParticipantId());
	}

	// Done on the last page: the step is over, and the next one draws over the message.
	private CompletableFuture<Optional<MessageEditData>> finished(long member, String session) {
		open.remove(member);
		done(member, session);

		return CompletableFuture.completedFuture(Optional.empty());
	}

	// Ends the member's picker, when one is open.
	private void end(long member) {
		DialogHandle handle = open.remove(member);
		if (handle != null) handle.end();
	}

	// Ends the step for the member: Done on the last page, or no group shown to them.
	private void done(long member, String session) {
		journeys.signal(session, Object.class, JourneySignal.builder(Signal.DONE).actorId(member).build());
	}

	/**
	 * The signals the step hears: the member is done.
	 */
	enum Signal implements JourneySignalType {
		DONE
	}
}
