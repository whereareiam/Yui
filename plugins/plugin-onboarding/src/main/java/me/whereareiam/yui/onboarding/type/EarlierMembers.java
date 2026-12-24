package me.whereareiam.yui.onboarding.type;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * What happens to the members who were in the guild before: {@code ask-once} or {@code leave} in an
 * {@code earlier-members} of {@code settings.yml}. The one of the file is about the members who never finished
 * onboarding, the one of a group of steps about the verified members who never saw one of its steps.
 */
public enum EarlierMembers {
	/**
	 * Each of them is asked once, at the first start of Yui that finds them, and never again after, whether they
	 * answered or not.
	 */
	@JsonProperty("ask-once")
	ASK_ONCE,
	/**
	 * They are left alone: a trigger or {@code /yui verify} starts onboarding for those who never finished it, and a
	 * step reaches the verified ones only through what its plugin offers otherwise.
	 */
	@JsonProperty("leave")
	LEAVE
}
