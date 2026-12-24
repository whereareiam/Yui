package me.whereareiam.yui.links.onboarding;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.plugin.optional.WithPlugin;
import me.whereareiam.yui.links.api.model.LinkTarget;
import me.whereareiam.yui.links.member.LinkedMembers;
import me.whereareiam.yui.links.source.LinkSources;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Tells what Onboarding asks a member to link: the accounts written with the step a running plugin links, without
 * those the member is known to have.
 */
@Component
@RequiredArgsConstructor
@WithPlugin("onboarding")
class AskedTargets {
	private final @NotNull OnboardingService onboarding;
	private final @NotNull LinkSources sources;
	private final @NotNull LinkedMembers members;

	/**
	 * Reads them as Links starts, so that a mistake in them stops it then.
	 *
	 * @throws IllegalArgumentException when they are not written as {@link LinkStepSettings}
	 */
	@PostConstruct
	void check() {
		named();
	}

	/**
	 * @return the targets written with the step, as Onboarding's settings stand; none when it is not listed there
	 */
	@NotNull List<LinkTarget> named() {
		return onboarding.settings(LinkStep.ID, LinkStepSettings.class).map(LinkStepSettings::getAccounts).orElseGet(List::of);
	}

	/**
	 * @return whether a member goes on only once they linked an account of each, as Onboarding's settings stand
	 */
	boolean isRequired() {
		return onboarding.settings(LinkStep.ID, LinkStepSettings.class).map(LinkStepSettings::isRequired).orElse(false);
	}

	/**
	 * @return the targets a running plugin links, in the order they are asked
	 */
	@NotNull List<LinkTarget> all() {
		return named().stream().filter(target -> sources.find(target).isPresent()).toList();
	}

	/**
	 * @param member a member
	 * @return the targets they may still link an account of
	 */
	@NotNull List<LinkTarget> open(long member) {
		return all().stream().filter(target -> !members.isLinked(target, member)).toList();
	}

	/**
	 * @param member a member
	 * @param done   a target they were asked for, whose plugin may have stopped since
	 * @return the targets after it they may still link an account of
	 */
	@NotNull List<LinkTarget> openAfter(long member, @NotNull LinkTarget done) {
		List<LinkTarget> asked = named();
		List<LinkTarget> after = asked.subList(asked.indexOf(done) + 1, asked.size());

		return open(member).stream().filter(after::contains).toList();
	}

	/**
	 * @return whether the links of every target asked for were told since Yui started, before which
	 *         {@link #open} may name one the member is linked with
	 */
	boolean isKnown() {
		return named().stream().allMatch(members::isKnown);
	}
}
