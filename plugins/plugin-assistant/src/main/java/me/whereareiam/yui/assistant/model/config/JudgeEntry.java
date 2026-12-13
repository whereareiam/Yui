package me.whereareiam.yui.assistant.model.config;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.Nullable;

/**
 * One judge of {@code settings.yml}, by its name: a model of a judging provider ({@code model}, written
 * {@code provider/model}, such as TypeSafe's {@code typesafe/jev-latest}) or a chain whose models are asked for yes or
 * no ({@code chain}). A judge names one of the two.
 *
 * <pre>{@code
 * judges:
 *   jev:
 *     model: typesafe/jev-latest
 *   quick:
 *     chain: cheap
 * }</pre>
 */
@Getter
@Setter
public class JudgeEntry {
	private @Nullable String model;
	private @Nullable String chain;
}
