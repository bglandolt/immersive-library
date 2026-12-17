package immersivelibrary;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

/**
 * Shared pieces for the Immersive mods and ToroQuest Revamped. For now, one: tabs on the right edge of the player's inventory
 * (client.tabs.InventoryTabs), so each mod's screen opens from its own tab instead of buttons laid on top of each other.
 * <p>
 * Nothing here runs on a server; a server may have it or not (acceptableRemoteVersions).
 */
@Mod(modid = ImmersiveLibrary.MODID, name = ImmersiveLibrary.NAME, version = ImmersiveLibrary.VERSION, acceptedMinecraftVersions = "[1.12.2]", acceptableRemoteVersions = "*")
public class ImmersiveLibrary
{
	public static final String MODID = "immersivelibrary";
	public static final String NAME = "Immersive Library";
	public static final String VERSION = "1.0.1";
	public static final Logger LOG = LogManager.getLogger(NAME);

	@Mod.EventHandler
	public void preInit(FMLPreInitializationEvent event)
	{
		if ( event.getSide().isClient() ) immersivelibrary.client.tabs.VanillaTabs.register();
	}

	/** Every tab, by id, in the log: the names the config's tab order and hidden list take. */
	@Mod.EventHandler
	public void postInit(FMLPostInitializationEvent event)
	{
		if ( event.getSide().isClient() ) immersivelibrary.client.tabs.InventoryTabs.logTabs();
	}
}
