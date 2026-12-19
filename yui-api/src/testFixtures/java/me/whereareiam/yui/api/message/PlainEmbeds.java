package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.config.style.embed.Embed;
import net.dv8tion.jda.api.EmbedBuilder;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Starts every kind of embed empty, without a style: for tests that build embeds and read only what they put in. An
 * embed asked for by name is titled with its name, so a test sees which one was asked for.
 */
public final class PlainEmbeds implements Embeds {
	@Override
	public @NotNull EmbedBuilder primary() {
		return new EmbedBuilder();
	}

	@Override
	public @NotNull EmbedBuilder secondary() {
		return new EmbedBuilder();
	}

	@Override
	public @NotNull EmbedBuilder success() {
		return new EmbedBuilder();
	}

	@Override
	public @NotNull EmbedBuilder warning() {
		return new EmbedBuilder();
	}

	@Override
	public @NotNull EmbedBuilder error() {
		return new EmbedBuilder();
	}

	@Override
	public @NotNull EmbedBuilder info() {
		return new EmbedBuilder();
	}

	@Override
	public boolean has(@NotNull String name) {
		return true;
	}

	@Override
	public @NotNull EmbedBuilder of(@NotNull String name, @NotNull Map<String, ? extends Value> values) {
		return new EmbedBuilder().setTitle(name);
	}

	@Override
	public @NotNull EmbedBuilder of(@NotNull Embed embed, @NotNull Map<String, ? extends Value> values) {
		return new EmbedBuilder().setTitle(embed.getBase());
	}

	@Override
	public @NotNull List<String> faults(@NotNull Embed embed, @NotNull Predicate<String> known) {
		return List.of();
	}
}
