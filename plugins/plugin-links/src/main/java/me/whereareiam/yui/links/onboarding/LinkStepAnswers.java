package me.whereareiam.yui.links.onboarding;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.journey.JourneyService;
import me.whereareiam.yui.api.journey.model.JourneySignal;
import me.whereareiam.yui.api.journey.type.JourneySignalType;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Key;
import me.whereareiam.yui.api.plugin.optional.WithPlugin;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.links.api.LinkSource;
import me.whereareiam.yui.links.api.model.LinkTarget;
import me.whereareiam.yui.links.member.model.LinkEvent;
import me.whereareiam.yui.links.message.GeneratedOnboardingMessages;
import me.whereareiam.yui.links.message.OnboardingMessages;
import me.whereareiam.yui.links.source.LinkSources;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hears what moves a member on from the {@link LinkStep}: their Not now, or the source that says they are linked. Each
 * signal carries the target, so that one of a target the member is past is told apart.
 */
@Component
@RequiredArgsConstructor
@WithPlugin("onboarding")
class LinkStepAnswers {
	/**
	 * The target a signal is about.
	 */
	static final Key<LinkTarget> TARGET = Key.of("links.target", LinkTarget.class);

	private static final OnboardingMessages MESSAGES = new GeneratedOnboardingMessages();

	private final @NotNull AskedTargets targets;
	private final @NotNull LinkSources sources;
	private final @NotNull JourneyService journeys;
	private final @NotNull InteractionService interactions;
	private final @NotNull TextService texts;
	private final @NotNull Scheduler scheduler;
	private final @NotNull Map<Long, Place> places = new ConcurrentHashMap<>();

	/**
	 * Waits for the member's answer about a target. What Links knows may lack their account, such as after their profile
	 * was cleared, so the source is asked too.
	 *
	 * @param member  the member
	 * @param session their journey
	 * @param target  what they are asked to link
	 */
	void await(long member, @NotNull String session, @NotNull LinkTarget target) {
		places.put(member, new Place(session, target));
		sources.find(target).ifPresent(source -> source.isLinked(target.getName(), member).thenAccept(linked -> {
			if (linked) signal(member, target, Signal.LINKED);
		}));
	}

	/**
	 * @return whether the member is asked about the target now
	 */
	boolean isAwaited(long member, @NotNull LinkTarget target) {
		Place place = places.get(member);

		return place != null && place.target().equals(target);
	}

	/**
	 * The member is past the step.
	 */
	void forget(long member) {
		places.remove(member);
	}

	@ComponentListener(LinkStepLook.LINK)
	public void onLink(@NotNull ButtonInteractionEvent event) {
		LinkTarget target = target(event);
		LinkSource source = target == null ? null : sources.find(target).orElse(null);
		if (source != null) source.begin(target.getName(), event);
		// The plugin that links it stopped, so there is nothing to wait for.
		else onLater(event);
	}

	@ComponentListener(LinkStepLook.CHECK)
	public void onCheck(@NotNull ButtonInteractionEvent event) {
		long member = event.getUser().getIdLong();
		LinkTarget target = target(event);
		LinkSource source = target == null ? null : sources.find(target).orElse(null);
		if (source == null) {
			event.deferEdit().queue();
			signal(member, target, Signal.LATER);
			return;
		}

		event.deferReply(true).queue();
		source.isLinked(target.getName(), member).whenComplete((linked, failure) -> {
			if (failure != null) {
				event.getHook().editOriginal(texts.resolve(MESSAGES.unavailable(), member)).queue();
				return;
			}
			if (Boolean.TRUE.equals(linked)) {
				event.getHook().deleteOriginal().queue();
				signal(member, target, Signal.LINKED);
				return;
			}
			event.getHook().editOriginal(texts.resolve(MESSAGES.notLinkedYet(), member)).queue();
		});
	}

	@ComponentListener(LinkStepLook.LATER)
	public void onLater(@NotNull ButtonInteractionEvent event) {
		event.deferEdit().queue();
		signal(event.getUser().getIdLong(), target(event), Signal.LATER);
	}

	@EventListener
	public void onLinked(@NotNull LinkEvent.Linked linked) {
		signal(linked.member(), linked.target(), Signal.LINKED);
	}

	@EventListener
	public void onListed(@NotNull LinkEvent.Listed listed) {
		LinkTarget target = listed.target();
		places.keySet().stream()
				.filter(member -> !targets.open(member).contains(target))
				.forEach(member -> signal(member, target, Signal.LINKED));
	}

	private @Nullable LinkTarget target(ButtonInteractionEvent event) {
		String written = interactions.getPayload(event);

		return written == null ? null : LinkTarget.parse(written);
	}

	// Apart from what set it off, which may be the step being entered.
	private void signal(long member, @Nullable LinkTarget target, Signal type) {
		Place place = places.get(member);
		if (place == null || !place.target().equals(target)) return;

		JourneySignal signal = JourneySignal.builder(type).attribute(TARGET, target).actorId(member).build();
		scheduler.run("links-onboarding", () -> journeys.findSession(place.session(), Object.class)
				.ifPresent(session -> journeys.signal(session.getId(), Object.class, signal)));
	}

	/**
	 * What the step hears about a target: an account is linked, or the member does not want to now.
	 */
	enum Signal implements JourneySignalType {
		LINKED,
		LATER
	}

	/**
	 * Where a member is: their journey and what they are asked to link.
	 */
	private record Place(@NotNull String session, @NotNull LinkTarget target) {
	}
}
