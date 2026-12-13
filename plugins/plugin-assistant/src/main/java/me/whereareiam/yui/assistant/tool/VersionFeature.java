package me.whereareiam.yui.assistant.tool;

import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import me.whereareiam.parley.model.feature.Tool;
import me.whereareiam.yui.api.BuildConfig;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Yui's own version, as the build that runs says it: the tool {@code assistant_version}, for a member who asks which
 * version runs. It says nothing of the AI model or its provider, which the house rules keep to themselves.
 */
public final class VersionFeature implements AgentFeature {
	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		Tool version = Tool.named("assistant_version")
				.describedAs("Tells which version of " + BuildConfig.NAME + ", the bot you are part of, runs here. It says nothing "
						+ "about the AI model behind you.")
				.action(arguments -> BuildConfig.NAME + " " + BuildConfig.VERSION);

		return new Contribution(List.of(), List.of(version));
	}
}
