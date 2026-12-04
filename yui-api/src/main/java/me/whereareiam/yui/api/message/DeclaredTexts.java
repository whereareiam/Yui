package me.whereareiam.yui.api.message;

import org.jetbrains.annotations.NotNull;

/**
 * A module of Yui whose jar carries the defaults of the messages it declares with {@code @Messages}: any class of
 * that jar names it. Each of Yui's modules that declares messages makes one bean of it, so its defaults are read; a
 * plugin needs none, its texts are found through its main class.
 *
 * <pre>{@code
 * @Bean
 * public DeclaredTexts commandTexts() {
 *     return new DeclaredTexts(CommandMessages.class);
 * }
 * }</pre>
 *
 * @param anchor a class of the module's jar
 */
public record DeclaredTexts(@NotNull Class<?> anchor) {
}
