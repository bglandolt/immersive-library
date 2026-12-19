package immersivelibrary;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;

/**
 * Shared pieces for the Immersive mods and ToroQuest Revamped:
 * <ul>
 * <li>tabs on the right edge of the player's inventory (client.tabs.InventoryTabs), so each mod's screen opens from its own tab
 * instead of buttons laid on top of each other;</li>
 * <li>fog that several mods can ask for at once without clashing (api.FogApi), from the server or on the client, and faces
 * that come out of it (api.FogFaces);</li>
 * <li>which mod a click belongs to (client.input.ClickClaims), so a struggle, a selector or an ability takes a click before a
 * combat mod swings with it. Client only;</li>
 * <li>poses that mods put players and mobs in, with rules for poses that meet and sent to every player who can see them
 * (api.Poses); drawn by Mo' Bends where it is installed;</li>
 * <li>what a player is drawn as (client.forms.PlayerForms): one whole-body form at a time, by rank (a sheep over the beast
 * over a bat over a skeleton), and moves such as being knocked flat applied around whichever is drawn. Client only.</li>
 * </ul>
 * Mo' Bends is optional: the library loads without it, and touches it only on a client that has it. Mods whose moves need it
 * (ToroQuest Revamped, Immersive Combat) require it themselves.
 * Anyone can join a server with or without the library (acceptableRemoteVersions); the server sends fog and poses only to
 * clients that have it.
 */
@Mod(modid = ImmersiveLibrary.MODID, name = ImmersiveLibrary.NAME, version = ImmersiveLibrary.VERSION, acceptedMinecraftVersions = "[1.12.2]", dependencies = ImmersiveLibrary.DEPENDENCIES, acceptableRemoteVersions = "*")
public class ImmersiveLibrary
{
	public static final String MODID = "immersivelibrary";
	public static final String NAME = "Immersive Library";
	public static final String VERSION = "0.0.0-dev";
	/** Mo' Bends' mod id. */
	public static final String MOBENDS = "mobends";
	/** Optional: loaded after Mo' Bends when it is there, so Mo' Bends' client core exists before poses are declared. */
	public static final String DEPENDENCIES = "after:" + MOBENDS;
	public static final Logger LOG = LogManager.getLogger(NAME);

	@Mod.EventHandler
	public void preInit(FMLPreInitializationEvent event)
	{
		immersivelibrary.net.LibNetwork.register();
		if ( event.getSide().isClient() )
		{
			immersivelibrary.client.tabs.VanillaTabs.register();
			net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new immersivelibrary.client.FogEvents());
			net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new immersivelibrary.client.PoseEvents());
			net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new immersivelibrary.client.FogFaceEvents());
		}
	}

	/** Every tab, by id, in the log: the names the config's tab order and hidden list take. And every click claimant, in the order asked. */
	@Mod.EventHandler
	public void postInit(FMLPostInitializationEvent event)
	{
		if ( event.getSide().isClient() )
		{
			immersivelibrary.client.tabs.InventoryTabs.logTabs();
			immersivelibrary.client.input.ClickClaims.logClaimants();
		}
	}

	/** Every player form, in the order asked, and every move: once every mod has registered its own, in whatever loading step. */
	@Mod.EventHandler
	public void loadComplete(FMLLoadCompleteEvent event)
	{
		if ( event.getSide().isClient() ) immersivelibrary.client.forms.PlayerForms.logForms();
	}

	/** A server stopped (a singleplayer world closed): it forgets the poses it sent. */
	@Mod.EventHandler
	public void serverStopped(FMLServerStoppedEvent event)
	{
		immersivelibrary.net.PoseSync.clear();
	}
}
