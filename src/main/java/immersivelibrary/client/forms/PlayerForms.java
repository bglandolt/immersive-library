package immersivelibrary.client.forms;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.client.forms.RankedEntries.Entry;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * What a player is drawn as, decided once, in one place. Several mods draw a player as something else: a sheep while
 * polymorphed (ToroQuest), the beast while the werewolf curse has them (ToroQuest), a bat (Immersive Combat's vampires), a
 * wither skeleton for a keystone look (Immersive Combat's Dread Knight). Each cancelling the player's drawing at a priority
 * of its own decided who won by priority and registration order, so a polymorphed Dread Knight stayed a skeleton.
 * <p>
 * A mod registers a {@link Form} with a rank, on the client, during loading ({@link #register}). Each time a player is
 * drawn, the forms are asked highest rank first; the first that is active draws them, and no other is asked. The
 * player's own drawing is cancelled, and with it whatever other mods would do to it later in RenderPlayerEvent.Pre (a
 * size, a lift). A player no form claims is drawn as themselves.
 * <p>
 * A {@link Move} turns or moves the whole drawing (a player knocked flat on their back): it is applied around whichever
 * form draws the player, or around their own model, so a knocked-down skeleton lies down as a knocked-down player does.
 * <p>
 * Only the drawing: what a form does in play (its size, its speed, what it may hold) stays the server's and each mod's
 * own. First person follows the same choice through {@link #drawnAs}.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = ImmersiveLibrary.MODID, value = Side.CLIENT)
public final class PlayerForms
{
	/** Put on the player against their will, for a while (a polymorph): over every other form. */
	public static final int IMPOSED = 400;
	/** A curse that takes the whole body (a werewolf's beast): over abilities and looks. */
	public static final int CURSE = 300;
	/** A shape the player takes for a while by an ability (a vampire's bat): over a look. */
	public static final int ABILITY = 200;
	/** A look the player wears all the time (a keystone's): under everything else. */
	public static final int LOOK = 100;

	/** A whole-body form a player can be drawn as. */
	public interface Form
	{
		/**
		 * Whether the player is this form now, as this client knows it (from the server). Asked every time a player is drawn,
		 * in the world and on the inventory screen, until a form says yes: keep it cheap.
		 */
		boolean isActive(EntityPlayer player);

		/**
		 * Draws the player as this form at the event's place, in place of their own model, which is already cancelled. Any
		 * {@link Move} that applies is already applied around this: the player's angles are as the move left them, so a
		 * stand-in posed from them ({@link #copyPose}) lies as the player would. Drawing nothing is allowed (a form that hides
		 * an invisible player).
		 */
		void render(RenderPlayerEvent.Pre event);
	}

	/** A whole-body move of the drawing, applied around whatever draws the player. */
	public interface Move
	{
		/**
		 * Moves this drawing of the player, if this move is on for it: turns and shifts the matrix (already pushed, popped
		 * after) about the feet at x, y, z, and sets any of the player's angles it needs for this drawing. Returns whether it
		 * did; if not, it must have changed nothing, and {@link #end} is not called.
		 */
		boolean begin(EntityPlayer player, double x, double y, double z, float partialTicks);

		/** Puts back what {@link #begin} set on the player (not the matrix: the library pops that). */
		void end(EntityPlayer player);
	}

	/* Highest rank first; equal ranks in the order registered */
	private static final RankedEntries<Form> FORMS = new RankedEntries<>();
	/* In the order registered (every move has the same rank) */
	private static final RankedEntries<Move> MOVES = new RankedEntries<>();

	/* The player whose own model is drawn moved now (RenderPlayerEvent.Pre to Post), and the moves begun on it */
	@Nullable
	private static EntityPlayer moved;
	private static List<Entry<Move>> movedBy = Collections.emptyList();

	private PlayerForms()
	{
	}

	/**
	 * Draws players as {@code form} from now on whenever it is active and no form of a higher rank ({@link #IMPOSED},
	 * {@link #CURSE}, {@link #ABILITY}, {@link #LOOK}, or a number between) is. On the client, during loading. A second form
	 * with the same id is ignored.
	 */
	public static void register(String id, int rank, Form form)
	{
		FORMS.add(id, rank, form);
	}

	/** Applies {@code move} around every drawing of a player from now on, after the moves registered before it. On the client, during loading. */
	public static void registerMove(String id, Move move)
	{
		MOVES.add(id, 0, move);
	}

	/** The id of the form the player is drawn as now, or null for their own model: for first-person hands and anything else that must agree. */
	@Nullable
	public static String drawnAs(EntityPlayer player)
	{
		Entry<Form> form = FORMS.first(each -> each.isActive(player), "Player form");
		return form == null ? null : form.id;
	}

	/**
	 * Poses a stand-in that is never in the world as the player is now, for a form to draw: place, angles, walk, hurt
	 * flash, standing, sneaking, sprinting, age. What only some stand-ins take (held items, swings, a death, their own
	 * facing) each form sets after this.
	 */
	public static void copyPose(EntityPlayer player, EntityLivingBase standIn)
	{
		standIn.setPosition(player.posX, player.posY, player.posZ);
		standIn.prevPosX = player.prevPosX;
		standIn.prevPosY = player.prevPosY;
		standIn.prevPosZ = player.prevPosZ;
		standIn.lastTickPosX = player.lastTickPosX;
		standIn.lastTickPosY = player.lastTickPosY;
		standIn.lastTickPosZ = player.lastTickPosZ;
		standIn.ticksExisted = player.ticksExisted;

		standIn.rotationYaw = player.rotationYaw;
		standIn.prevRotationYaw = player.prevRotationYaw;
		standIn.rotationPitch = player.rotationPitch;
		standIn.prevRotationPitch = player.prevRotationPitch;
		standIn.renderYawOffset = player.renderYawOffset;
		standIn.prevRenderYawOffset = player.prevRenderYawOffset;
		standIn.rotationYawHead = player.rotationYawHead;
		standIn.prevRotationYawHead = player.prevRotationYawHead;

		standIn.limbSwing = player.limbSwing;
		standIn.limbSwingAmount = player.limbSwingAmount;
		standIn.prevLimbSwingAmount = player.prevLimbSwingAmount;
		standIn.hurtTime = player.hurtTime;
		standIn.maxHurtTime = player.maxHurtTime;
		standIn.onGround = player.onGround;
		standIn.setSneaking(player.isSneaking());
		standIn.setSprinting(player.isSprinting());
	}

	/** Lists every form in the log, in the order they are asked, and every move. */
	public static void logForms()
	{
		for (Entry<Form> entry : FORMS.all())
			ImmersiveLibrary.LOG.info("Player form: {} (rank {})", entry.id, entry.rank);
		for (Entry<Move> entry : MOVES.all())
			ImmersiveLibrary.LOG.info("Player move: {}", entry.id);
	}

	/*
	 * The form, if one is active: drawn here in place of the player, inside the moves. HIGH rather than HIGHEST: a mod that
	 * draws a player at another time of the frame (Immersive Combat's Shadowform, at the end of the world) cancels their
	 * drawing at HIGHEST and draws them again then, and the form is drawn that second time.
	 */
	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void drawForm(RenderPlayerEvent.Pre event)
	{
		if ( FORMS.isEmpty() ) return;
		EntityPlayer player = event.getEntityPlayer();
		Entry<Form> form = FORMS.first(each -> each.isActive(player), "Player form");
		if ( form == null ) return;

		event.setCanceled(true);
		List<Entry<Move>> begun = beginMoves(player, event.getX(), event.getY(), event.getZ(), event.getPartialRenderTick());
		try
		{
			form.value.render(event);
		} catch (RuntimeException e)
		{
			FORMS.broke(form, "Player form", e);
		} finally
		{
			endMoves(player, begun);
		}
	}

	/* The player drawn as themselves: the moves around their own model, until Post. Last, so no later handler cancels the drawing once it is moved (its Post would not come) */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void moveOwnDrawing(RenderPlayerEvent.Pre event)
	{
		if ( MOVES.isEmpty() || moved != null ) return;
		EntityPlayer player = event.getEntityPlayer();
		List<Entry<Move>> begun = beginMoves(player, event.getX(), event.getY(), event.getZ(), event.getPartialRenderTick());
		if ( begun.isEmpty() ) return;
		moved = player;
		movedBy = begun;
	}

	/* Last, so other mods put back what they did inside the moves first */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void endOwnDrawing(RenderPlayerEvent.Post event)
	{
		if ( moved == null || event.getEntityPlayer() != moved ) return;
		stopOwnDrawing();
	}

	/* Should a Post not have come (another mod cancelled the drawing after it was moved): the player's angles back, and the matrix popped */
	@SubscribeEvent
	public static void frameEnd(TickEvent.RenderTickEvent event)
	{
		if ( event.phase == TickEvent.Phase.END && moved != null ) stopOwnDrawing();
	}

	private static void stopOwnDrawing()
	{
		EntityPlayer player = moved;
		List<Entry<Move>> begun = movedBy;
		moved = null;
		movedBy = Collections.emptyList();
		endMoves(player, begun);
	}

	/* Pushes a matrix and begins every move that applies; the moves begun, to end in reverse. None: the matrix is popped again and the list is empty */
	private static List<Entry<Move>> beginMoves(EntityPlayer player, double x, double y, double z, float partialTicks)
	{
		if ( MOVES.isEmpty() ) return Collections.emptyList();
		List<Entry<Move>> begun = null;
		GlStateManager.pushMatrix();
		for (Entry<Move> entry : MOVES.all())
		{
			if ( entry.broken ) continue;
			try
			{
				if ( !entry.value.begin(player, x, y, z, partialTicks) ) continue;
			} catch (RuntimeException e)
			{
				MOVES.broke(entry, "Player move", e);
				continue;
			}
			if ( begun == null ) begun = new ArrayList<>(2);
			begun.add(entry);
		}
		if ( begun != null ) return begun;
		GlStateManager.popMatrix();
		return Collections.emptyList();
	}

	/* Ends the moves begun, last first, and pops the matrix pushed for them */
	private static void endMoves(EntityPlayer player, List<Entry<Move>> begun)
	{
		if ( begun.isEmpty() ) return;
		for (int i = begun.size() - 1; i >= 0; i--)
		{
			Entry<Move> entry = begun.get(i);
			try
			{
				entry.value.end(player);
			} catch (RuntimeException e)
			{
				MOVES.broke(entry, "Player move", e);
			}
		}
		GlStateManager.popMatrix();
	}
}
