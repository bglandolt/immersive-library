package immersivelibrary.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.LibraryConfig;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Faces that come out of the fog: the drawing, fading and movement, for any mod's fog. The mod keeps what is its own:
 * the pictures (its textures), when a face comes, and what it means. Client only: on a server every call here does
 * nothing.
 *
 * <ol>
 * <li>In pre-init, on the client: {@link #declareSprites}{@code ("toroquest:particle/haunt_face_0", ...)}, the
 * textures (under {@code assets/<modid>/textures/}) the library puts on the block atlas for faces.</li>
 * <li>When a face should come: {@link #spawn}{@code (FogFace.of("toroquest:haunt", sprites...))} puts one at the edge
 * of the viewer's sight, out in the open with a clear line from the eyes, or {@link #spawnAt} at a place of the mod's
 * choosing. {@link #count} says how many of a mod's faces are out, to keep to one at a time.</li>
 * </ol>
 *
 * <p>Players can turn faces off on their client (config: Fog &gt; Show Fog Faces). At most {@link #MAX_FACES} are
 * out at once; leaving a world ends them all.</p>
 *
 * <p>This class is the library's promise to other mods: methods here are only ever added to, never changed.</p>
 */
public final class FogFaces
{
	/** Goes up by one when something is added here. */
	public static final int VERSION = 1;
	/** Most faces out at once, from every mod. */
	public static final int MAX_FACES = 8;

	private static final Set<String> SPRITES = new LinkedHashSet<>();

	private FogFaces()
	{
	}

	/**
	 * Textures for faces, as "modid:path" under {@code assets/<modid>/textures/} without ".png" (such as
	 * "toroquest:particle/haunt_face_0"). Call in pre-init, on the client: they go on the block atlas when it is next
	 * stitched. A name that isn't "modid:path" is skipped and logged.
	 */
	public static synchronized void declareSprites(String... names)
	{
		if (names == null)
		{
			return;
		}
		for (String name : names)
		{
			if (name == null || name.indexOf(':') <= 0 || name.endsWith(":") || name.endsWith(".png"))
			{
				ImmersiveLibrary.LOG.warn("Fog face sprite '{}' skipped: a name like modid:particle/face_0 is needed.", name);
				continue;
			}
			SPRITES.add(name);
		}
	}

	/** Every face texture declared, in order. Not for other mods. */
	public static synchronized List<String> declaredSprites()
	{
		return Collections.unmodifiableList(new ArrayList<>(SPRITES));
	}

	/** True when the name was declared. */
	public static synchronized boolean isDeclared(String sprite)
	{
		return SPRITES.contains(sprite);
	}

	/**
	 * Brings a face out at the edge of the viewer's sight, as the face's placement says: out in the open air (under the
	 * sky or trees) with a clear line from the eyes. Whether one came: not when faces are off, when the fog it belongs
	 * to is clear, when there is no place for it after a few tries, when {@link #MAX_FACES} are out, or when none of
	 * its sprites is declared and on the atlas. Client main thread only.
	 */
	public static boolean spawn(FogFace face)
	{
		return onClient() && face != null && immersivelibrary.client.FogFaceEvents.spawn(face.copy(), null);
	}

	/** Brings a face out at a place of the mod's choosing (the middle of the face). As {@link #spawn} otherwise. */
	public static boolean spawnAt(FogFace face, double x, double y, double z)
	{
		return onClient() && face != null && immersivelibrary.client.FogFaceEvents.spawn(face.copy(), new double[] { x, y, z });
	}

	/** How many of one owner's faces are out now (0 on a server). */
	public static int count(String owner)
	{
		return onClient() ? immersivelibrary.client.FogFaceEvents.count(owner) : 0;
	}

	/** Ends one owner's faces at once (when its fog is lifted by force, say). */
	public static void clear(String owner)
	{
		if (onClient())
		{
			immersivelibrary.client.FogFaceEvents.clear(owner);
		}
	}

	private static boolean onClient()
	{
		return FMLCommonHandler.instance().getSide() == Side.CLIENT && LibraryConfig.FOG.faces;
	}
}
