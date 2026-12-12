package me.whereareiam.yui.api.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Offers a method of a bean as an action, something a member sets off, for example with a button or menu of a panel. Yui
 * finds these methods in its own context and in each plugin's, like {@link ComponentListener} methods, and names a
 * plugin's action with its id: {@code @Action("open")} of the plugin {@code tickets} is {@code tickets:open}. Yui's own
 * actions carry no id.
 *
 * <p>The method is public and takes an {@link me.whereareiam.yui.api.action.ActionContext}, alone or followed by its
 * input: the type a control's {@code with:} is read into, with a menu's chosen option beside it, the way
 * configuration files are read, so a field the type does not have is refused when the control is bound. The action
 * answers through the context's interaction; a refusal of its own is an
 * {@link me.whereareiam.yui.api.exception.ActionRefusedException}, which Yui answers in a reply only the member sees.
 * Its label is the text {@code <id>.actions.<name>.label} of its owner's texts ({@code actions.<name>.label} for Yui's
 * own).</p>
 *
 * <pre>{@code
 * @Action("open")
 * public void open(ActionContext context, OpenTicket input) { ... }
 * }</pre>
 *
 * <p>A name is made of lower-case letters, digits and {@code -}. A method of another shape, one that is not public,
 * or a name taken already stops its context from starting.</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Action {
	/**
	 * @return the action's name within its owner
	 */
	String value();
}
