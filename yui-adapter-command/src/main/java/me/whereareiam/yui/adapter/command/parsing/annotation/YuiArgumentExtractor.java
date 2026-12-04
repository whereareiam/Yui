package me.whereareiam.yui.adapter.command.parsing.annotation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Default;
import org.incendo.cloud.annotations.AnnotationParser;
import org.incendo.cloud.annotations.ArgumentMode;
import org.incendo.cloud.annotations.SyntaxFragment;
import org.incendo.cloud.annotations.descriptor.ArgumentDescriptor;
import org.incendo.cloud.annotations.extractor.ArgumentExtractor;
import org.incendo.cloud.annotations.extractor.ParameterNameExtractor;
import org.incendo.cloud.component.DefaultValue;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Custom argument extractor that recognizes Yui's {@link me.whereareiam.yui.api.annotation.command.Argument}
 * annotation and adapts it to Cloud's argument descriptor format.
 * <p>
 * This implementation mirrors Cloud's StandardArgumentExtractor but works with Yui annotations.
 */
@RequiredArgsConstructor
class YuiArgumentExtractor implements ArgumentExtractor {
	private final @NotNull AnnotationParser<?> annotationParser;
	private final ParameterNameExtractor parameterNameExtractor = ParameterNameExtractor.simple();

	@Override
	public @NotNull Collection<@NotNull ArgumentDescriptor> extractArguments(
			@NotNull List<@NotNull SyntaxFragment> syntax,
			@NotNull Method method
	) {
		final Map<String, SyntaxFragment> variableFragments = new HashMap<>();
		syntax.stream()
				.filter(fragment -> fragment.argumentMode() != ArgumentMode.LITERAL)
				.forEach(fragment -> variableFragments.put(fragment.major(), fragment));

		final Collection<ArgumentDescriptor> arguments = new ArrayList<>();
		for (final Parameter parameter : method.getParameters()) {
			final String parameterName = parameterNameExtractor.extract(parameter);
			final DefaultValue<?, ?> defaultValue = defaultValue(parameter);

			// Without Yui's @Argument, a parameter is an argument when the syntax names it
			if (!parameter.isAnnotationPresent(Argument.class)) {
				if (variableFragments.get(parameterName) != null)
					arguments.add(inferred(parameter, parameterName, defaultValue));

				continue;
			}

			arguments.add(declared(parameter, parameterName, defaultValue));
		}

		return arguments;
	}

	// The default of a parameter with Yui's @Default, which only has a value.
	private @Nullable DefaultValue<?, ?> defaultValue(Parameter parameter) {
		if (!parameter.isAnnotationPresent(Default.class)) return null;

		final Default defaultAnnotation = parameter.getAnnotation(Default.class);

		return DefaultValue.parsed(annotationParser.processString(defaultAnnotation.value()));
	}

	// An argument the syntax names, without Yui's @Argument.
	private ArgumentDescriptor inferred(Parameter parameter, String parameterName, @Nullable DefaultValue<?, ?> defaultValue) {
		return ArgumentDescriptor.builder()
				.parameter(parameter)
				.defaultValue(defaultValue)
				.name(parameterName)
				.build();
	}

	// An argument Yui's @Argument declares.
	private ArgumentDescriptor declared(Parameter parameter, String parameterName, @Nullable DefaultValue<?, ?> defaultValue) {
		final Argument yuiArgument = parameter.getAnnotation(Argument.class);
		// If value() is empty, infer from parameter name (mirrors Cloud's behaviour)
		final String rawName = yuiArgument.value().isEmpty()
				? parameterName
				: yuiArgument.value();
		final String name = annotationParser.processString(rawName);

		final String parserName = nullIfEmpty(annotationParser.processString(yuiArgument.parser()));
		final String suggestions = nullIfEmpty(annotationParser.processString(yuiArgument.suggestions()));
		final String description = nullIfEmpty(annotationParser.processString(yuiArgument.description()));

		return ArgumentDescriptor.builder()
				.parameter(parameter)
				.name(name)
				.parserName(parserName)
				.defaultValue(defaultValue)
				.description(description != null ? annotationParser.mapDescription(description) : null)
				.suggestions(suggestions)
				.build();
	}

	private static @Nullable String nullIfEmpty(@NotNull String string) {
		return string.isEmpty() ? null : string;
	}
}
