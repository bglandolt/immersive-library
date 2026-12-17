package immersivelibrary.client.tabs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.LibraryConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Tabs down the right edge of the survival inventory, one for each screen a mod opens from it (ToroQuest's quest log, Immersive Combat's
 * talents). The right edge, as the recipe book opens on the left and potion effects show on the left. A mod registers its tab once, on the
 * client, during loading ({@link #register}); the library does the rest. Packs and players reorder and hide them in the config (LibraryConfig).
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = ImmersiveLibrary.MODID, value = Side.CLIENT)
public final class InventoryTabs
{
	/** The tab: its plain look at the top of the sheet, lit on hover below it (TAB_WIDTH by TAB_HEIGHT each, on a 64 by 64 sheet). */
	private static final ResourceLocation TEXTURE = new ResourceLocation(ImmersiveLibrary.MODID, "textures/gui/inventory_tab.png");
	/** A tab's size, how far its open side tucks under the inventory's edge, the gap between tabs, and where the first sits below the inventory's top (pixels). */
	private static final int TAB_WIDTH = 28, TAB_HEIGHT = 24, TAB_TUCK = 3, TAB_GAP = 2, FIRST_TOP = 8;
	/** The survival inventory's width (GuiInventory's xSize). */
	private static final int INVENTORY_WIDTH = 176;
	/** Button ids well away from vanilla's (the recipe book's is 10) and from other mods' usual picks; one per tab from here. */
	private static final int FIRST_ID = 0x1A7B00;

	private static final List<InventoryTab> TABS = new ArrayList<>();
	/** The tabs' buttons in the inventory open now, empty when none is. */
	private static final List<TabButton> BUTTONS = new ArrayList<>();

	private InventoryTabs()
	{
	}

	/** Adds {@code tab} to every survival inventory from now on. A second tab with the same id is ignored. */
	public static void register(InventoryTab tab)
	{
		for (InventoryTab other : TABS)
			if ( other.id.equals(tab.id) ) return;
		TABS.add(tab);
	}

	/** The tabs as they stack, top first: the config's order, then the rest by their own; without the hidden ones. */
	static List<InventoryTab> shown()
	{
		final List<String> order = Arrays.asList(LibraryConfig.TABS.order);
		List<String> hidden = Arrays.asList(LibraryConfig.TABS.hidden);
		List<InventoryTab> shown = new ArrayList<>();
		for (InventoryTab tab : TABS)
			if ( !hidden.contains(tab.id) ) shown.add(tab);
		Collections.sort(shown, Comparator.comparingInt((InventoryTab t) -> order.contains(t.id) ? order.indexOf(t.id) : order.size()).thenComparingInt(t -> t.order)
				.thenComparing(t -> t.id));
		return shown;
	}

	/** Whether the tab {@code id} is registered and not hidden. */
	static boolean isShown(String id)
	{
		if ( Arrays.asList(LibraryConfig.TABS.hidden).contains(id) ) return false;
		for (InventoryTab tab : TABS)
			if ( tab.id.equals(id) ) return true;
		return false;
	}

	/** Lists every tab's id in the log, for the config. */
	public static void logTabs()
	{
		for (InventoryTab tab : TABS)
			ImmersiveLibrary.LOG.info("Inventory tab: {}", tab.id);
	}

	@SubscribeEvent
	public static void onInit(GuiScreenEvent.InitGuiEvent.Post event)
	{
		BUTTONS.clear();
		if ( !(event.getGui() instanceof GuiInventory) ) return;
		Minecraft mc = Minecraft.getMinecraft();
		int id = FIRST_ID;
		for (InventoryTab tab : shown())
		{
			if ( !tab.visible(mc) ) continue;
			TabButton button = new TabButton(id++, tab);
			BUTTONS.add(button);
			event.getButtonList().add(button);
		}
		VanillaTabs.inventoryOpened((GuiInventory) event.getGui(), event.getButtonList());
		layout((GuiInventory) event.getGui());
	}

	/** The recipe book and potion effects move the inventory sideways: the tabs stay on its edge. */
	@SubscribeEvent
	public static void onDrawPre(GuiScreenEvent.DrawScreenEvent.Pre event)
	{
		if ( event.getGui() instanceof GuiInventory ) layout((GuiInventory) event.getGui());
	}

	/** The hovered tab's tooltip, after everything else is drawn so nothing covers it. */
	@SubscribeEvent
	public static void onDrawPost(GuiScreenEvent.DrawScreenEvent.Post event)
	{
		if ( !(event.getGui() instanceof GuiInventory) ) return;
		for (TabButton button : BUTTONS)
		{
			if ( !button.isMouseOver() ) continue;
			List<String> lines = button.tab.tooltip(Minecraft.getMinecraft());
			if ( !lines.isEmpty() )
				GuiUtils.drawHoveringText(lines, event.getMouseX(), event.getMouseY(), event.getGui().width, event.getGui().height, -1, Minecraft.getMinecraft().fontRenderer);
			return;
		}
	}

	@SubscribeEvent
	public static void onClick(GuiScreenEvent.ActionPerformedEvent.Pre event)
	{
		if ( !(event.getGui() instanceof GuiInventory) || !(event.getButton() instanceof TabButton) ) return;
		/* Cancelled, so vanilla's press sound isn't played for it: played here. */
		event.setCanceled(true);
		event.getButton().playPressSound(Minecraft.getMinecraft().getSoundHandler());
		((TabButton) event.getButton()).tab.click(Minecraft.getMinecraft());
	}

	/** Where the tabs are on {@code gui} now, for JEI to keep its item list clear of them (compat.JeiTabs); empty if it isn't the inventory open. */
	public static List<java.awt.Rectangle> areas(GuiInventory gui)
	{
		List<java.awt.Rectangle> areas = new ArrayList<>();
		if ( Minecraft.getMinecraft().currentScreen != gui ) return areas;
		layout(gui);
		for (TabButton button : BUTTONS)
			areas.add(new java.awt.Rectangle(button.x, button.y, button.width, button.height));
		return areas;
	}

	private static void layout(GuiInventory gui)
	{
		int y = gui.getGuiTop() + FIRST_TOP;
		for (TabButton button : BUTTONS)
		{
			button.x = gui.getGuiLeft() + INVENTORY_WIDTH - TAB_TUCK;
			button.y = y;
			y += TAB_HEIGHT + TAB_GAP;
		}
	}

	private static final class TabButton extends GuiButton
	{
		final InventoryTab tab;

		TabButton(int id, InventoryTab tab)
		{
			super(id, 0, 0, TAB_WIDTH, TAB_HEIGHT, "");
			this.tab = tab;
		}

		@Override
		public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks)
		{
			if ( !this.visible ) return;
			this.hovered = mouseX >= this.x && mouseY >= this.y && mouseX < this.x + this.width && mouseY < this.y + this.height;
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			GlStateManager.enableBlend();
			mc.getTextureManager().bindTexture(TEXTURE);
			drawModalRectWithCustomSizedTexture(this.x, this.y, 0, this.hovered ? TAB_HEIGHT : 0, TAB_WIDTH, TAB_HEIGHT, 64, 64);
			/* The icon in the middle of the part that hangs off the edge. */
			int iconX = this.x + TAB_TUCK + (TAB_WIDTH - TAB_TUCK - InventoryTab.ICON_WIDTH) / 2;
			int iconY = this.y + (TAB_HEIGHT - InventoryTab.ICON_HEIGHT) / 2;
			this.tab.drawIcon(mc, iconX, iconY, this.hovered);
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			GlStateManager.disableBlend();
		}
	}
}
