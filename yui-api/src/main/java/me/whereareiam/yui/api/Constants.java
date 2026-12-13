package me.whereareiam.yui.api;

/**
 * The fixed names Yui and its plugins share: Yui's version, the folders below Yui's working directory and the names
 * of Yui's own audit entries, which {@code audit.yml} refers to.
 */
public final class Constants {
	public static final String PREFIX = "system";
	public static final String VERSION = BuildConfig.VERSION;

	public static final class Structure {
		public static final String pluginsDir = "plugins";
		public static final String stylesDir = "style";
		public static final String messagesDir = "messages";
	}

	/**
	 * Yui's own audit entries; {@code audit.yml} names them to send one elsewhere or nowhere.
	 */
	public static final class AuditEntries {
		public static final String MEMBER_JOIN = "member.join";
		public static final String MEMBER_LEAVE = "member.leave";
		public static final String MEMBER_KICK = "member.kick";
		public static final String MEMBER_ROLE = "member.role";
		public static final String UPDATE_AVAILABLE = "update.available";
		public static final String AUTHORITY_CHANNEL_CREATED = "authority.channel-created";
		public static final String AUTHORITY_CHANNEL_TAKEN = "authority.channel-taken";
		public static final String AUTHORITY_CHANNEL_DELETED = "authority.channel-deleted";
		public static final String AUTHORITY_ROLE_CREATED = "authority.role-created";
		public static final String AUTHORITY_ROLE_TAKEN = "authority.role-taken";
		public static final String AUTHORITY_ROLE_DELETED = "authority.role-deleted";
		public static final String AUTHORITY_DECLINED = "authority.declined";
	}
}
