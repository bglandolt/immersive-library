package immersivelibrary.api;

import immersivelibrary.fog.FogStack;
import immersivelibrary.net.FogMessage;
import immersivelibrary.net.LibNetwork;
import net.minecraft.entity.player.EntityPlayerMP;

/**
 * Fog that several mods can ask for at once. Each caller picks a source id, such as "immersivespawning:horde/1234",
 * and asks for fog under it; asking again under the same id changes that fog; releasing it fades it out. Fogs from
 * different sources mix: the thickest sets how far a player can see, the colours are averaged. Nothing a source does
 * touches another source's fog.
 *
 * <p>Two ways in:</p>
 * <ul>
 * <li><b>From the server</b> ({@link #request(EntityPlayerMP, String, Fog)}, {@link #release(EntityPlayerMP, String,
 * int)}): sends a small message to that one player, if their client has this library ({@link #canSee}). Call on the
 * server thread.</li>
 * <li><b>On the client</b> ({@link #request(String, Fog)}, {@link #release(String, int)}): for client-side effects.
 * Call on the client's main thread only.</li>
 * </ul>
 *
 * <p>The fog is drawn with Forge's fog events only: thicker linear fog and a colour turned toward the one asked for,
 * in open air only (never under water, in lava or while blind). It never makes the fog thinner than it already is.
 * Players can turn it off on their client (config: Fog > Show Fog From Mods). Leaving a world or changing dimension clears it all.</p>
 *
 * <p>This class is the library's promise to other mods: methods here are only ever added to, never changed.</p>
 */
public final class FogApi
{
	/** Goes up by one when something is added here. */
	public static final int VERSION = 1;

	/** Every fog shown on this client. Client main thread only. */
	private static final FogStack CLIENT = new FogStack();

	private FogApi()
	{
	}

	// ---------------------------------------------------------------- server side

	/** True when the player's client has this library, so a fog sent to them will show. */
	public static boolean canSee(EntityPlayerMP player)
	{
		return LibNetwork.hasLibrary(player);
	}

	/**
	 * Shows the source's fog to one player (fading in over the fog's fade time), or changes it. Does nothing for a
	 * player whose client lacks the library, or for an id that is empty or longer than 64 characters. Returns whether
	 * it was sent.
	 */
	public static boolean request(EntityPlayerMP player, String source, Fog fog)
	{
		if (fog == null || !FogStack.validSource(source) || !canSee(player))
		{
			return false;
		}
		LibNetwork.CHANNEL.sendTo(FogMessage.request(source, fog), player);
		return true;
	}

	/**
	 * Fades the source's fog out for one player, over {@code fadeTicks}, or over the fog's own fade time when below
	 * 0. 0: at once. Returns whether it was sent.
	 */
	public static boolean release(EntityPlayerMP player, String source, int fadeTicks)
	{
		if (!FogStack.validSource(source) || !canSee(player))
		{
			return false;
		}
		LibNetwork.CHANNEL.sendTo(FogMessage.release(source, fadeTicks), player);
		return true;
	}

	// ---------------------------------------------------------------- client side

	/** Shows the source's fog on this client, or changes it. False when turned away (bad id, too many sources). */
	public static boolean request(String source, Fog fog)
	{
		return CLIENT.request(source, fog);
	}

	/** Fades the source's fog out on this client; below 0 uses the fog's own fade time, 0 is at once. */
	public static void release(String source, int fadeTicks)
	{
		CLIENT.release(source, fadeTicks);
	}

	/** True when the source shows fog on this client, fading or not. */
	public static boolean isShowing(String source)
	{
		return CLIENT.has(source);
	}

	/** The client's fogs. For the library's own render handler. */
	public static FogStack clientStack()
	{
		return CLIENT;
	}
}
