package me.whereareiam.yui.interests;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.persistence.Tables;
import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import me.whereareiam.yui.interests.condition.GroupChecks;
import me.whereareiam.yui.interests.journey.InterestsStep;
import me.whereareiam.yui.interests.model.Groups;
import me.whereareiam.yui.interests.model.InterestsSettings;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import me.whereareiam.yui.onboarding.api.type.EarlierMembers;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Interests, a plugin of Yui: members say what they are here for in groups of items, each group asked when its
 * {@code requires} holds, as a step of onboarding and later with {@code /interests}, and hold each picked item's role.
 * It gives the condition {@code interests:picked}. Its folder {@code plugins/interests/} holds {@code groups/},
 * {@code settings.yml}, {@code commands.yml} and {@code messages/<locale>/}.
 */
@Plugin
@Tables
@RequiredArgsConstructor
public class Interests implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "interests";

	private final ObjectProvider<InterestsSettings> settings;
	private final ObjectProvider<GroupChecks> checks;
	private final ObjectProvider<Groups> groups;
	private final ObjectProvider<OnboardingService> onboarding;

	@Override
	public void enable(ExtensionContext context) {
		checks.getObject().bind();
		boolean ask = settings.getObject().getEarlierMembers() == EarlierMembers.ASK_ONCE && !groups.getObject().all().isEmpty();
		if (ask) onboarding.getObject().askOnce(InterestsStep.ID);
	}
}
