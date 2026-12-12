package me.whereareiam.yui.common.panel.config;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * The files of {@code panels/}, by their path inside it without extension ({@code server}, {@code events/winter}),
 * each with its panels by name, as {@link PanelsProvider} read and checked them.
 */
@Getter
public class PanelFiles {
	private final @NotNull Map<String, Map<String, PanelSettings>> files;

	/**
	 * @param files the files' panels
	 */
	public PanelFiles(@NotNull Map<String, Map<String, PanelSettings>> files) {
		this.files = Map.copyOf(files);
	}
}
