package me.whereareiam.yui.assistant.api;

import me.whereareiam.yui.assistant.api.exception.ToolMistakeException;
import me.whereareiam.yui.assistant.api.model.ToolCall;
import me.whereareiam.yui.assistant.api.model.ToolParameter;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A tool a plugin offers Assistant's agents, such as opening a ticket. An agent may call it once its entry in
 * an agent in {@code agents/} names it as {@code <plugin id>:<name>}. A plugin that also runs without Assistant lists it
 * under {@code optionalDependencies} and marks its tools {@code @WithPlugin("assistant")}.
 *
 * <pre>{@code
 * @Component
 * @WithPlugin("assistant")
 * public final class OpenTicketTool implements AssistantTool {
 *     public String name() { return "open"; }
 *     public String description() { return "Opens a ticket for the member, when they ask for staff help."; }
 *     public List<ToolParameter> parameters() { return List.of(ToolParameter.text("subject", "What it is about")); }
 *     public String run(ToolCall call) {
 *         Ticket ticket = tickets.open(call.getContext().getMember(), call.getArguments().text("subject"));
 *         return "Opened ticket " + ticket.getChannel() + ".";
 *     }
 * }
 * }</pre>
 */
public interface AssistantTool {
	/**
	 * The tool's name, in lower case with underscores, unique within its plugin. Agents name it {@code <plugin id>:<name>},
	 * and the model knows it as {@code <plugin id>_<name>}.
	 *
	 * @return the name
	 */
	@NotNull String name();

	/**
	 * What the tool does and when an agent calls it, as the model reads it.
	 *
	 * @return the description
	 */
	@NotNull String description();

	/**
	 * What the model passes.
	 *
	 * @return the parameters
	 */
	@NotNull List<ToolParameter> parameters();

	/**
	 * Runs the tool for one message. It runs off Discord's thread, so it may wait for Discord or the database.
	 *
	 * @param call the message it runs for, and the model's arguments
	 * @return the result the model reads
	 * @throws ToolMistakeException when the model can correct the call, such as a missing argument
	 */
	@NotNull String run(@NotNull ToolCall call);
}
