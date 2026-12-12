package me.whereareiam.yui.assistant.tool;

import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import me.whereareiam.parley.model.feature.Tool;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Staff help for a help agent, for one message: when its knowledge does not cover the question, it calls
 * {@code offer_staff_help} with the question in a sentence, and its answer then carries a button that calls the staff.
 */
public final class StaffFeature implements AgentFeature {
	private final AtomicReference<String> offered = new AtomicReference<>();

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		Tool offer = Tool.named("offer_staff_help")
				.describedAs("Offers the member a button that calls the staff, when your knowledge does not cover their question "
						+ "and they need a human. Call it at most once, then tell them they can press it.")
				.text("summary", "Their question in one sentence, for the staff")
				.action(arguments -> {
					offered.set(arguments.text("summary"));

					return "The member now sees a button that calls the staff. Tell them they can press it.";
				});

		return new Contribution(List.of(), List.of(offer));
	}

	/**
	 * The question the agent offered staff help for while answering, if it did.
	 *
	 * @return the question in a sentence, or empty
	 */
	public @NotNull Optional<String> offered() {
		return Optional.ofNullable(offered.get());
	}
}
