package me.whereareiam.yui.example.command;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/commands.yml}: the texts of {@code /hello}, as {@code greeting.commands.hello.*}. Its
 * description and example are the ones Discord shows; an installation translates them in {@code messages/<locale>/}.
 */
@Messages("greeting.commands")
public interface CommandMessages {
	Hello hello();

	interface Hello {
		@Default("Says hello")
		Message description();

		@Default("/hello")
		Message example();

		/**
		 * The greeting; {@code {mention}} is who ran the command, {@code {emoji}} the one of {@code settings.yml}.
		 */
		@Default("Hello {mention} {emoji}")
		Message reply(String mention, String emoji);
	}
}
