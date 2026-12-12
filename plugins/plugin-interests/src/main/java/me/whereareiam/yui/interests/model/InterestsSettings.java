package me.whereareiam.yui.interests.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.onboarding.api.type.EarlierMembers;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * {@code plugins/interests/settings.yml}: whether the verified members who were there before the groups were asked
 * are asked them once, through Onboarding. Yui reads it through the constructor marked {@code @JsonCreator}; the
 * constructor without parameters holds the defaults.
 *
 * <pre>{@code
 * earlier-members: ask-once
 * }</pre>
 */
@Getter
public class InterestsSettings {
	@JsonProperty("earlier-members")
	private final @NotNull EarlierMembers earlierMembers;

	public InterestsSettings() {
		this(EarlierMembers.LEAVE);
	}

	@JsonCreator
	public InterestsSettings(@JsonProperty("earlier-members") EarlierMembers earlierMembers) {
		this.earlierMembers = Objects.requireNonNullElse(earlierMembers, EarlierMembers.LEAVE);
	}
}
