package me.whereareiam.yui.assistant.api;

import org.jetbrains.annotations.NotNull;

/**
 * Where plugins offer their tools to Assistant's agents. A plugin that depends on {@code assistant} receives it and
 * registers its tools as it starts; closing the registration, as its context closes, takes them away again.
 *
 * <pre>{@code
 * public void enable(ExtensionContext context) {
 *     context.onClose(tools.register(ID, new OpenTicketTool(tickets)));
 * }
 * }</pre>
 */
public interface AssistantTools {
	/**
	 * Offers a tool, known to agents as {@code <owner>:<name>}.
	 *
	 * @param owner the offering plugin's id
	 * @param tool  the tool
	 * @return the registration, which takes the tool away when closed
	 * @throws IllegalStateException when the owner already offers a tool of that name
	 */
	@NotNull AutoCloseable register(@NotNull String owner, @NotNull AssistantTool tool);
}
