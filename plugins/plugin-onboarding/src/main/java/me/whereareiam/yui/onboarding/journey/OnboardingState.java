package me.whereareiam.yui.onboarding.journey;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import me.whereareiam.yui.api.conversation.Conversation;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * One member's onboarding while it runs: the conversation it happens in, the message its steps edit, and, for a verified
 * member asked again, the steps they are asked.
 */
@Getter
@RequiredArgsConstructor
public class OnboardingState {
	private final long member;
	private final Conversation conversation;

	/**
	 * Who started it by hand, or null when Yui did.
	 */
	private final @Nullable Long initiator;

	/**
	 * The steps a verified member is asked again ({@code OnboardingService#ask}); empty for a member who onboards in
	 * full.
	 */
	private final @NotNull Set<String> asked;

	/**
	 * The message the steps show and edit, once it is sent.
	 */
	@Setter
	private volatile @Nullable Message message;

	/**
	 * @return whether this is a verified member asked some steps again, rather than onboarding in full
	 */
	public boolean isAsking() {
		return !asked.isEmpty();
	}
}
