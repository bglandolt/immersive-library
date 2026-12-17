package immersivelibrary.client.tabs;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.LibraryConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.advancements.GuiScreenAdvancements;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The library's own tabs, for vanilla's screens: the recipe book and the advancements. Either can be hidden or moved in the config like any other. */
@SideOnly(Side.CLIENT)
public final class VanillaTabs
{
	public static final String RECIPE_BOOK = ImmersiveLibrary.MODID + ":recipe_book", ADVANCEMENTS = ImmersiveLibrary.MODID + ":advancements";
	/** Vanilla's recipe book button: its id in the inventory, and its picture (plain at the top, lit below it, 20x18 each). */
	private static final int RECIPE_BUTTON_ID = 10;
	private static final ResourceLocation RECIPE_TEXTURE = new ResourceLocation("textures/gui/recipe_button.png");
	/** What the advancements tab shows (placeholder): vanilla's knowledge book. */
	private static final ItemStack ADVANCEMENTS_ICON = new ItemStack(Items.KNOWLEDGE_BOOK);

	/** Vanilla's recipe book button in the inventory open now: the tab presses it. Null when none is open. */
	private static GuiButton recipeButton;
	/** GuiScreen.actionPerformed, which is how the inventory hears its recipe book button pressed. */
	private static Method actionPerformed;

	private VanillaTabs()
	{
	}

	public static void register()
	{
		/* The recipe book at the top, where its button sat; the advancements last. */
		InventoryTabs.register(new RecipeBookTab());
		InventoryTabs.register(new AdvancementsTab());
	}

	/** The inventory has opened (InventoryTabs): finds vanilla's recipe book button, and hides it while the tab does its job. */
	static void inventoryOpened(GuiInventory gui, List<GuiButton> buttons)
	{
		recipeButton = null;
		for (GuiButton button : buttons)
			if ( button.id == RECIPE_BUTTON_ID ) recipeButton = button;
		if ( recipeButton != null && LibraryConfig.TABS.hideRecipeButton && InventoryTabs.isShown(RECIPE_BOOK) ) recipeButton.visible = false;
	}

	private static final class RecipeBookTab extends InventoryTab
	{
		RecipeBookTab()
		{
			super(RECIPE_BOOK, 0);
		}

		@Override
		public void drawIcon(Minecraft mc, int x, int y, boolean hovered)
		{
			mc.getTextureManager().bindTexture(RECIPE_TEXTURE);
			GuiScreen.drawModalRectWithCustomSizedTexture(x, y, 0, hovered ? 19 : 0, ICON_WIDTH, ICON_HEIGHT, 256, 256);
		}

		@Override
		public List<String> tooltip(Minecraft mc)
		{
			return Collections.singletonList(I18n.format("immersivelibrary.tab.recipe_book"));
		}

		/** Presses vanilla's recipe book button, hidden or not: the book opens or closes as it always does. */
		@Override
		public void click(Minecraft mc)
		{
			if ( recipeButton == null || !(mc.currentScreen instanceof GuiInventory) ) return;
			try
			{
				if ( actionPerformed == null ) actionPerformed = ObfuscationReflectionHelper.findMethod(GuiScreen.class, "func_146284_a", void.class, GuiButton.class);
				actionPerformed.invoke(mc.currentScreen, recipeButton);
			} catch (Exception e)
			{
				ImmersiveLibrary.LOG.error("The recipe book tab couldn't open the recipe book", e);
			}
		}
	}

	private static final class AdvancementsTab extends InventoryTab
	{
		AdvancementsTab()
		{
			super(ADVANCEMENTS, 100);
		}

		@Override
		public void drawIcon(Minecraft mc, int x, int y, boolean hovered)
		{
			RenderHelper.enableGUIStandardItemLighting();
			mc.getRenderItem().renderItemAndEffectIntoGUI(ADVANCEMENTS_ICON, x + (ICON_WIDTH - 16) / 2, y + (ICON_HEIGHT - 16) / 2);
			RenderHelper.disableStandardItemLighting();
		}

		@Override
		public List<String> tooltip(Minecraft mc)
		{
			return Collections.singletonList(I18n.format("gui.advancements"));
		}

		/**
		 * Closes the inventory as its own key does (the server puts the crafting grid back), then opens the advancements, as their key does in the world.
		 * Not while an item is on the cursor: closing would drop it.
		 */
		@Override
		public void click(Minecraft mc)
		{
			if ( mc.player == null || !mc.player.inventory.getItemStack().isEmpty() ) return;
			mc.player.closeScreen();
			mc.displayGuiScreen(new GuiScreenAdvancements(mc.player.connection.getAdvancementManager()));
		}
	}
}
