package me.whereareiam.yui.adapter.command.parsing.annotation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Command;
import org.incendo.cloud.annotations.AnnotationParser;
import org.incendo.cloud.annotations.descriptor.CommandDescriptor;
import org.incendo.cloud.annotations.descriptor.ImmutableCommandDescriptor;
import org.incendo.cloud.annotations.extractor.CommandExtractor;
import org.incendo.cloud.util.annotation.AnnotationAccessor;
import org.jetbrains.annotations.NotNull;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;

/**
 * Custom command extractor that recognizes Yui's {@link me.whereareiam.yui.api.annotation.command.Command}
 * annotation instead of Cloud's annotation.
 * <p>
 * The methods of the instance's class are handed over by Spring's {@link ReflectionUtils#doWithLocalMethods}.
 */
@RequiredArgsConstructor
class YuiCommandExtractor implements CommandExtractor {
	private final @NotNull AnnotationParser<?> annotationParser;

	@Override
	public @NotNull Collection<@NotNull CommandDescriptor> extractCommands(@NotNull Object instance) {
		final AnnotationAccessor classAnnotations = AnnotationAccessor.of(instance.getClass());
		final Command classCommand = classAnnotations.annotation(Command.class);
		final String syntaxPrefix = classCommand == null ? "" : annotationParser.processString(classCommand.value()) + " ";

		final Collection<CommandDescriptor> commandDescriptors = new ArrayList<>();
		ReflectionUtils.doWithLocalMethods(instance.getClass(), method -> {
			final Command yuiCommand = method.getAnnotation(Command.class);
			if (yuiCommand != null) commandDescriptors.add(descriptor(method, syntaxPrefix, yuiCommand));
		});

		return commandDescriptors;
	}

	// The command one annotated method declares.
	private CommandDescriptor descriptor(Method method, String syntaxPrefix, Command yuiCommand) {
		method.trySetAccessible();
		if (Modifier.isStatic(method.getModifiers()))
			throw new IllegalArgumentException(String.format(
					"@Command annotated method '%s' is static! @Command annotated methods should not be static.",
					method.getName()
			));

		final String syntax = syntaxPrefix + annotationParser.processString(yuiCommand.value());

		return ImmutableCommandDescriptor.builder()
				.method(method)
				.syntax(annotationParser.syntaxParser().parseSyntax(method, syntax))
				.commandToken(syntax.split(" ")[0].split("\\|")[0])
				.requiredSender(Object.class) // Yui's @Command doesn't have requiredSender, use Object
				.build();
	}
}
