package immersivelibrary.client.mobends;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import goblinbob.mobends.core.addon.AddonAnimationRegistry;
import goblinbob.mobends.core.addon.AddonHelper;
import goblinbob.mobends.core.addon.IAddon;
import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.LibraryConfig;
import immersivelibrary.api.Poses;
import immersivelibrary.pose.PoseNames;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;

/**
 * Hands each mod's declared poses (api.Poses) to Mo' Bends, so its animators read "modid:name" and "modid:name_ticks".
 * Client only, and only ever loaded when Mo' Bends is installed (api.Poses asks Loader first): this is the one class of
 * the library that names a Mo' Bends class.
 *
 * <p>The library registers one Mo' Bends addon, under its own id. When Mo' Bends hands it a registry
 * ({@code registerContent}: once Mo' Bends' client core exists, at once if it already does), it makes one registry per
 * mod that declared poses, {@code new AddonAnimationRegistry(modId)}, so each reader is named under that mod's own id.
 * One addon, not one per mod: Mo' Bends after 2.0.0-alpha.3 keeps only one addon of each class. The constructor is
 * public in 2.0.0-alpha.3 and in Mo' Bends' current source. Mo' Bends takes new names until its animators start
 * loading, then throws; a pose declared that late is refused.</p>
 *
 * <p>The readers run as Mo' Bends draws an entity: two map lookups each, and nothing for an entity in no pose.</p>
 */
public final class MoBendsPoses implements IAddon
{
	private static final MoBendsPoses INSTANCE = new MoBendsPoses();
	/** Names declared before Mo' Bends handed over its registry, by mod id. */
	private static final Map<String, Set<String>> WAITING = new LinkedHashMap<>();
	private static boolean registered;
	private static boolean ready;
	/** Keys Mo' Bends refused. */
	private static final Set<String> REFUSED = new LinkedHashSet<>();

	private MoBendsPoses()
	{
	}

	/**
	 * Called by api.Poses for each new pose: hands it to Mo' Bends now, or as soon as Mo' Bends asks for the library's
	 * content. False when Mo' Bends refused it (too late: its animators have started loading).
	 */
	public static synchronized boolean declare(String modId, String name)
	{
		if (ready)
		{
			return register(modId, name);
		}
		WAITING.computeIfAbsent(modId, k -> new LinkedHashSet<>()).add(name);
		if (!registered)
		{
			registered = true;
			// Mo' Bends may call registerContent right here, which takes the waiting name.
			AddonHelper.registerAddon(ImmersiveLibrary.MODID, INSTANCE);
		}
		return !REFUSED.contains(PoseNames.key(modId, name));
	}

	@Override
	public void registerContent(AddonAnimationRegistry libraryRegistry)
	{
		synchronized (MoBendsPoses.class)
		{
			ready = true;
			for (Map.Entry<String, Set<String>> mod : WAITING.entrySet())
			{
				for (String name : mod.getValue())
				{
					register(mod.getKey(), name);
				}
			}
			WAITING.clear();
		}
	}

	@Override
	public String getDisplayName()
	{
		return "Immersive Library poses";
	}

	private static boolean register(String modId, String name)
	{
		final String key = PoseNames.key(modId, name);
		try
		{
			AddonAnimationRegistry registry = new AddonAnimationRegistry(modId);
			registry.registerEntityFloatReader(name, EntityLivingBase.class, (EntityLivingBase entity) -> weight(entity, key));
			registry.registerEntityFloatReader(name + PoseNames.TICKS_SUFFIX, EntityLivingBase.class, (EntityLivingBase entity) -> ticks(entity, key));
			return true;
		}
		catch (RuntimeException e)
		{
			REFUSED.add(key);
			ImmersiveLibrary.LOG.error("Mo' Bends refused pose '{}': its animators can't read it.", key, e);
			return false;
		}
	}

	private static double weight(EntityLivingBase entity, String key)
	{
		if (!LibraryConfig.POSES.enabled)
		{
			return 0.0D;
		}
		return Poses.clientStore().weight(Poses.posedId(entity), key, Minecraft.getMinecraft().getRenderPartialTicks());
	}

	private static double ticks(EntityLivingBase entity, String key)
	{
		if (!LibraryConfig.POSES.enabled)
		{
			return 0.0D;
		}
		return Poses.clientStore().ticks(Poses.posedId(entity), key, Minecraft.getMinecraft().getRenderPartialTicks());
	}
}
