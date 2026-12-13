package me.whereareiam.yui.rooms.type;

/**
 * Who may join a room besides its owner and the members invited to it, one rule at a time.
 */
public enum Admission {
	/**
	 * Every member who may see the room's category.
	 */
	EVERYONE,
	/**
	 * Members who hold one of the room's roles.
	 */
	ROLES,
	/**
	 * Members who speak one of the room's languages, as their Yui profile says.
	 */
	LANGUAGES,
	/**
	 * Only the members invited to it.
	 */
	INVITED
}
