package me.whereareiam.yui.common.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * The messages of a plugin with the id {@code greeting}, whose defaults the test classes carry as its jar would.
 */
@Messages("greeting.hello")
public interface GreetingMessages {
	@Default("Hello {name}")
	Message reply(String name);
}
