package me.whereareiam.yui.assistant.model.config.agent;

import lombok.Getter;
import lombok.Setter;

/**
 * {@code memory} of an agent: it keeps short notes about members and reads its latest {@code notes} of a member when
 * they talk.
 */
@Getter
@Setter
public class MemoryEntry {
	private int notes = 10;
}
