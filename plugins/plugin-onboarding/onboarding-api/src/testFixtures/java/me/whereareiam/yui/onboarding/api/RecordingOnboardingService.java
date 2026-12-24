package me.whereareiam.yui.onboarding.api;

import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.LongPredicate;

/**
 * {@link OnboardingService} without Onboarding, for the tests of a plugin's step: it keeps what the step showed and which
 * steps were offered, gives each step the settings a test writes with it, and opens no conversation.
 */
public final class RecordingOnboardingService implements OnboardingService {
	private final Set<Long> verified = new HashSet<>();
	private final List<MessageEditData> shown = new ArrayList<>();
	private final Map<String, LongPredicate> offered = new HashMap<>();
	private final Map<String, Object> settings = new HashMap<>();

	/**
	 * @param member who counts as verified from now on
	 */
	public void verify(long member) {
		verified.add(member);
	}

	/**
	 * @return the messages shown, in their order
	 */
	public @NotNull List<MessageEditData> shown() {
		return shown;
	}

	/**
	 * @return the steps offered, by id, each with who has something to answer in it
	 */
	public @NotNull Map<String, LongPredicate> offered() {
		return offered;
	}

	/**
	 * @param step    a step's id
	 * @param written the settings the server wrote with it, of the type the step reads
	 */
	public void write(@NotNull String step, @NotNull Object written) {
		settings.put(step, written);
	}

	@Override
	public boolean isVerified(long member) {
		return verified.contains(member);
	}

	@Override
	public @NotNull CompletableFuture<Start> start(long member, @Nullable Long initiator) {
		return CompletableFuture.completedFuture(isVerified(member) ? Start.VERIFIED : Start.STARTED);
	}

	@Override
	public @NotNull CompletableFuture<Start> ask(long member, @NotNull Set<String> steps) {
		return CompletableFuture.completedFuture(Start.STARTED);
	}

	@Override
	public void offer(@NotNull String step, @NotNull LongPredicate open) {
		offered.put(step, open);
	}

	@Override
	public <T> @NotNull Optional<T> settings(@NotNull String step, @NotNull Class<T> type) {
		return Optional.ofNullable(settings.get(step)).map(type::cast);
	}

	@Override
	public @NotNull String notNow(long member) {
		return "Not now";
	}

	@Override
	public @NotNull CompletableFuture<Boolean> show(long member, @NotNull MessageEditData message) {
		shown.add(message);

		return CompletableFuture.completedFuture(true);
	}
}
