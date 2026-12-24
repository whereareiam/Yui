package me.whereareiam.yui.onboarding;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.persistence.Tables;
import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.journey.step.LanguagesStep;
import me.whereareiam.yui.onboarding.journey.step.ListedSteps;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.service.DefaultOnboardingService;
import me.whereareiam.yui.onboarding.type.EarlierMembers;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Onboarding, a plugin of Yui: a new member picks their languages in a conversation with Yui, takes the steps
 * its settings list, its own and other plugins', and is verified at the end. Its folder {@code plugins/onboarding/} holds
 * {@code settings.yml}, {@code commands.yml}, {@code audiences.yml} and {@code messages/<locale>/}. When it stops, its
 * running onboardings are put aside where they stand, and resume when it starts again.
 */
@Plugin
@Tables
@RequiredArgsConstructor
public class Onboarding implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "onboarding";

	private final ObjectProvider<OnboardingSettings> settings;
	private final ObjectProvider<DefaultOnboardingService> onboarding;
	private final ObjectProvider<OnboardingJourneys> journeys;
	private final ObjectProvider<ListedSteps> listed;
	private final ObjectProvider<LanguagesStep> languages;

	@Override
	public void enable(ExtensionContext context) {
		listed.getObject().bind();
		journeys.getObject().takeUp();
		if (settings.getObject().getEarlierMembers() == EarlierMembers.ASK_ONCE) onboarding.getObject().askEarlierMembers();
		onboarding.getObject().offer(LanguagesStep.ID, languages.getObject()::isOpen);
	}
}
