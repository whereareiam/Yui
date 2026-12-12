package me.whereareiam.yui.onboarding.api.type;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * What happens to the members who were in the guild before: {@code ask-once} or {@code leave} in a file's
 * {@code earlier-members}. Onboarding's own setting is about the members who never finished it; a plugin with a step of
 * onboarding writes the same setting for the verified members who never saw its step, and asks them with
 * {@link me.whereareiam.yui.onboarding.api.OnboardingService#askOnce}.
 *
 * <pre>{@code
 * if (settings.getEarlierMembers() == EarlierMembers.ASK_ONCE) onboarding.askOnce("interests");
 * }</pre>
 */
public enum EarlierMembers {
	/**
	 * Each of them is asked once, at the first start of Yui that finds them, and never again after, whether they
	 * answered or not.
	 */
	@JsonProperty("ask-once")
	ASK_ONCE,
	/**
	 * They are left alone: onboarding starts for them when a trigger or {@code /yui verify} says so, and a plugin's
	 * step reaches them only through what the plugin offers otherwise.
	 */
	@JsonProperty("leave")
	LEAVE
}
