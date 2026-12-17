package immersivelibrary.compat;

import java.awt.Rectangle;
import java.util.List;

import immersivelibrary.client.tabs.InventoryTabs;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.gui.IAdvancedGuiHandler;
import net.minecraft.client.gui.inventory.GuiInventory;

/**
 * JEI, if installed, keeps its item list clear of the inventory's tabs: it is told where they are, and lays itself out around them. Without JEI
 * this class is never loaded (JEI finds it by its annotation).
 */
@JEIPlugin
public class JeiTabs implements IModPlugin
{
	@Override
	public void register(IModRegistry registry)
	{
		registry.addAdvancedGuiHandlers(new IAdvancedGuiHandler<GuiInventory>()
		{
			@Override
			public Class<GuiInventory> getGuiContainerClass()
			{
				return GuiInventory.class;
			}

			@Override
			public List<Rectangle> getGuiExtraAreas(GuiInventory gui)
			{
				return InventoryTabs.areas(gui);
			}
		});
	}
}
