package immersivelibrary.client.mobends;

import java.util.HashMap;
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
 * Hands each mod's declared poses (api.Poses) to Mo' Bends, as one Mo' Bends addon per mod, registered under that mod's
 * own id, so its animators read "modid:name" and "modid:name_ticks". Client only.
 *
 * <p>Mo' Bends 2.0.0-alpha.3's addon API, the part of it this uses: {@code AddonHelper.registerAddon(modId, addon)};
 * the addon's {@code registerContent(registry)} is called once Mo' Bends' client core exists (at once, if it already
 * does: Mo' Bends creates it in its own pre-init, before the mods that require it). On that registry,
 * {@code registerEntityFloatReader(key, class, reader)} names a number animators read from the entity as "modid:key".
 * Mo' Bends takes new names until its animators start loading, then throws; a pose declared that late is refused.</p>
 *
 * <p>The readers run as Mo' Bends draws an entity: two map lookups each, and nothing for an entity in no pose.</p>
 */
public final class MoBendsPoses implements IAddon
{
	private static final Map<String, MoBendsPoses> BY_MOD = new HashMap<>();

	private final String modId;
	/** Names declared before Mo' Bends handed over its registry. */
	private final Set<String> waiting = new LinkedHashSet<>();
	/** Names Mo' Bends refused. */
	private final Set<String> refused = new LinkedHashSet<>();
	/** Mo' Bends' registry for this mod, once it has called registerContent. */
	private AddonAnimationRegistry registry;

	private MoBendsPoses(String modId)
	{
		this.modId = modId;
	}

	/**
	 * Called by api.Poses for each new pose: hands it to Mo' Bends now, or as soon as Mo' Bends asks for this mod's
	 * content. False when Mo' Bends refused it (too late: its animators have started loading).
	 */
	public static synchronized boolean declare(String modId, String name)
	{
		MoBendsPoses addon = BY_MOD.get(modId);
		if (addon == null)
		{
			addon = new MoBendsPoses(modId);
			BY_MOD.put(modId, addon);
			addon.waiting.add(name);
			// Mo' Bends may call registerContent right here, which takes the waiting name.
			AddonHelper.registerAddon(modId, addon);
			return !addon.refused.contains(name);
		}
		if (addon.registry == null)
		{
			addon.waiting.add(name);
			return true;
		}
		return addon.register(name);
	}

	@Override
	public void registerContent(AddonAnimationRegistry registry)
	{
		synchronized (MoBendsPoses.class)
		{
			this.registry = registry;
			for (String name : this.waiting)
			{
				register(name);
			}
			this.waiting.clear();
		}
	}

	@Override
	public String getDisplayName()
	{
		return "Immersive Library poses (" + this.modId + ")";
	}

	private boolean register(String name)
	{
		final String key = PoseNames.key(this.modId, name);
		try
		{
			this.registry.registerEntityFloatReader(name, EntityLivingBase.class, (EntityLivingBase entity) -> weight(entity, key));
			this.registry.registerEntityFloatReader(name + PoseNames.TICKS_SUFFIX, EntityLivingBase.class, (EntityLivingBase entity) -> ticks(entity, key));
			return true;
		}
		catch (RuntimeException e)
		{
			this.refused.add(name);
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
		return Poses.clientStore().weight(entity.getEntityId(), key, Minecraft.getMinecraft().getRenderPartialTicks());
	}

	private static double ticks(EntityLivingBase entity, String key)
	{
		if (!LibraryConfig.POSES.enabled)
		{
			return 0.0D;
		}
		return Poses.clientStore().ticks(entity.getEntityId(), key, Minecraft.getMinecraft().getRenderPartialTicks());
	}
}
