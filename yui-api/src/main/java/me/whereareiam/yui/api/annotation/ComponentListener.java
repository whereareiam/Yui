package me.whereareiam.yui.api.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method of a bean as the handler of the buttons and select menus whose listener path is the given one. Yui
 * finds these methods in its own context and in each plugin's, and registers them with that context's
 * {@link me.whereareiam.yui.api.service.InteractionService}, so a plugin's path is qualified with its id.
 *
 * <p>The method is public and takes the component's event, a {@code GenericComponentInteractionCreateEvent} or a
 * subtype, alone or after the {@link me.whereareiam.yui.api.model.Fluctlight} of the member who used the
 * component. A listener that is not public stops its context from starting; one that throws is logged.</p>
 *
 * <p>A component made with attributes that say who alone may use it
 * ({@link me.whereareiam.yui.api.model.ComponentAttributes.Builder#onlyFor(long)}) reaches its listener only when
 * they use it; anyone else reads Yui's one refusal, in a reply only they see.</p>
 *
 * <pre>{@code
 * @ComponentListener("language")
 * public void onLanguage(ButtonInteractionEvent event) { ... }
 * }</pre>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ComponentListener {
	String value();
}
