package immersivelibrary;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** config/immersivelibrary.cfg, also in the mod list's Config button. */
@Config(modid = ImmersiveLibrary.MODID)
public class LibraryConfig
{
	@Config.Name("Inventory Tabs")
	@Config.Comment("The tabs on the right edge of the inventory.")
	public static final Tabs TABS = new Tabs();

	public static class Tabs
	{
		@Config.Name("Order")
		@Config.Comment({ "Tab ids, top first. Tabs not listed go below these, in their own order.",
				"Ids: immersivelibrary:recipe_book, immersivelibrary:advancements, toroquest:quest_log, bettercombat:talents (the log file lists every tab when the game starts)." })
		public String[] order = {};

		@Config.Name("Hidden")
		@Config.Comment("Tab ids not shown.")
		public String[] hidden = {};

		@Config.Name("Hide Vanilla Recipe Button")
		@Config.Comment("While the recipe book tab shows, hide vanilla's recipe book button beside the crafting grid.")
		public boolean hideRecipeButton = true;

		@Config.Name("Ribbon Look")
		@Config.Comment("Client side. Draw the tabs as ribbon bookmarks. Off: the plain tabs from before.")
		public boolean ribbons = true;
	}

	@Config.Name("Fog")
	@Config.Comment("Fog that mods ask for (horde fog from Immersive Spawning, and later others).")
	public static final FogSettings FOG = new FogSettings();

	public static class FogSettings
	{
		@Config.Name("Show Fog From Mods")
		@Config.Comment("Client side. Off: the fog looks as it would without this library.")
		public boolean enabled = true;

		@Config.Name("Show Fog Faces")
		@Config.Comment("Client side. Off: no faces come out of the fog, whichever mod asks (ToroQuest's haunting, and later others).")
		public boolean faces = true;
	}

	@Config.Name("Poses")
	@Config.Comment("Poses that mods put players and mobs in (Immersive Combat's moves, and later others), drawn by Mo' Bends where it is installed.")
	public static final PoseSettings POSES = new PoseSettings();

	public static class PoseSettings
	{
		@Config.Name("Show Poses From Mods")
		@Config.Comment("Client side. Off: Mo' Bends draws players and mobs as it would without these mods' poses.")
		public boolean enabled = true;
	}

	@Mod.EventBusSubscriber(modid = ImmersiveLibrary.MODID)
	public static class Sync
	{
		@SubscribeEvent
		public static void onChanged(ConfigChangedEvent.OnConfigChangedEvent event)
		{
			if ( ImmersiveLibrary.MODID.equals(event.getModID()) ) ConfigManager.sync(ImmersiveLibrary.MODID, Config.Type.INSTANCE);
		}
	}
}
