package immersivelibrary.pose;

/**
 * The names a pose may have. Pure Java. A pose is named by the mod that declares it and its own name, and Mo' Bends
 * animators read it as "modid:name" (its weight, 0-1) and "modid:name_ticks" (ticks since it started).
 */
public final class PoseNames
{
	/** Longest pose name and longest mod id. */
	public static final int MAX_NAME = 32;
	public static final int MAX_MOD_ID = 64;
	/** What Mo' Bends animators add to a pose's name to read its clock. */
	public static final String TICKS_SUFFIX = "_ticks";

	private PoseNames()
	{
	}

	/** Lower case letters, digits and underscores, as Forge mod ids are. */
	public static boolean validModId(String modId)
	{
		return modId != null && !modId.isEmpty() && modId.length() <= MAX_MOD_ID && plain(modId, true);
	}

	/**
	 * snake_case, starting with a letter, at most {@link #MAX_NAME} long, and not ending in {@link #TICKS_SUFFIX}
	 * (that name is taken by the pose's clock).
	 */
	public static boolean validName(String name)
	{
		return name != null && !name.isEmpty() && name.length() <= MAX_NAME && name.charAt(0) >= 'a' && name.charAt(0) <= 'z'
				&& plain(name, false) && !name.endsWith(TICKS_SUFFIX);
	}

	/** The key a pose is stored and read under: "modid:name". */
	public static String key(String modId, String name)
	{
		return modId + ":" + name;
	}

	private static boolean plain(String s, boolean allowDot)
	{
		for (int i = 0; i < s.length(); i++)
		{
			char c = s.charAt(i);
			boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || (allowDot && c == '.');
			if (!ok)
			{
				return false;
			}
		}
		return true;
	}
}
