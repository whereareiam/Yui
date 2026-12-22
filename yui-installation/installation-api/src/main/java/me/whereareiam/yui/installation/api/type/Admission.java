package me.whereareiam.yui.installation.api.type;

/**
 * Which servers Yui serves of those it is invited to.
 */
public enum Admission {
	/**
	 * Every server it is invited to.
	 */
	EVERYONE,
	/**
	 * Only the servers {@code settings.yml} names, its {@code guild} and those under {@code servers}; it leaves any
	 * other.
	 */
	LISTED
}
