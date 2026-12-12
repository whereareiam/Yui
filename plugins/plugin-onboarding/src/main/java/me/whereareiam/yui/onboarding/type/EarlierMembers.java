package me.whereareiam.yui.onboarding.type;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * What happens to the members who were in the guild before and never finished onboarding: {@code ask-once} or
 * {@code leave} in {@code settings.yml}.
 */
public enum EarlierMembers {
	/**
	 * Each of them is asked once: Onboarding starts for them at the first start of Yui that finds them, and never again
	 * after, whether they finished or not.
	 */
	@JsonProperty("ask-once")
	ASK_ONCE,
	/**
	 * They are left alone; they start onboarding when a trigger or {@code /verify} says so.
	 */
	@JsonProperty("leave")
	LEAVE
}
