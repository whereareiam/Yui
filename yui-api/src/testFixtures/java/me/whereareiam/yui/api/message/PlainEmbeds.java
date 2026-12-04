package me.whereareiam.yui.api.message;

import net.dv8tion.jda.api.EmbedBuilder;
import org.jetbrains.annotations.NotNull;

/**
 * Starts every kind of embed empty, without a style: for tests that build embeds and read only what they put in.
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
}
