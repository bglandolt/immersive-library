package immersivelibrary.client.tabs;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * One tab on the right edge of the player's inventory (InventoryTabs.register). The library draws the tab, stacks it with the others by
 * {@link #order}, keeps it on the inventory as the recipe book moves it, and shows its tooltip; the mod draws its icon and says what a click
 * does.
 */
@SideOnly(Side.CLIENT)
public abstract class InventoryTab
{
	/** The space the icon is drawn in, at the middle of the part of the tab that hangs off the inventory (pixels). */
	public static final int ICON_WIDTH = 20, ICON_HEIGHT = 18;

	/** Which mod's tab it is, and which of them ("toroquest:quest_log"): for the log, and so the same tab can't be added twice. */
	public final String id;
	/** Where it goes in the stack, top first: lower is higher up. Ties go by id. */
	public final int order;

	protected InventoryTab(String id, int order)
	{
		this.id = id;
		this.order = order;
	}

	/** Whether the tab shows in this inventory (a mod's feature turned off in its config, say). Asked each time the inventory opens. */
	public boolean visible(Minecraft mc)
	{
		return true;
	}

	/**
	 * Draws the icon with its top left at ({@code x}, {@code y}), in an ICON_WIDTH by ICON_HEIGHT space. {@code hovered}: the mouse is over the
	 * tab. Its texture is the mod's to bind; the colour is white and blending on.
	 */
	public abstract void drawIcon(Minecraft mc, int x, int y, boolean hovered);

	/** The tooltip's lines while the mouse is over the tab (formatting codes allowed); empty for none. */
	public abstract List<String> tooltip(Minecraft mc);

	/** The tab was clicked, in the survival inventory, which is still open. */
	public abstract void click(Minecraft mc);
}
