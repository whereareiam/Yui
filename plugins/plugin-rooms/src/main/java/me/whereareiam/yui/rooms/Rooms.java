package me.whereareiam.yui.rooms;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.persistence.Tables;
import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import me.whereareiam.yui.rooms.room.RoomResumption;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Rooms, a plugin of Yui: members open voice channels of their own, by joining a door or with {@code /room}, and run
 * them from a panel in the room's chat: its name and limit, who may join, invites, kicks, a lock, handing it over and
 * presets. A room is a voice conversation of its owner, so Yui makes its channel, keeps who may join through Authority,
 * closes it once it stood empty and takes it up after a restart; its panel is one of Yui's panels, whose controls are
 * Rooms' actions. Its folder {@code plugins/rooms/} holds {@code rooms.yml}, {@code commands.yml} and
 * {@code messages/<locale>/}.
 */
@Plugin
@Tables
@RequiredArgsConstructor
public class Rooms implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it, and the purpose of its conversations.
	 */
	public static final String ID = "rooms";

	private final ObjectProvider<RoomResumption> resumption;

	@Override
	public void enable(ExtensionContext context) {
		resumption.getObject().resume();
	}
}
