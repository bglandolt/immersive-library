package immersivelibrary.client.input;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import immersivelibrary.ImmersiveLibrary;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Which mod a press of the attack or use mouse button belongs to, decided once, in one place. Several mods want the same
 * click: a player held fast struggles with it (ToroQuest's werewolf pin and Sandworm), an open selector picks with it
 * (ToroQuest's followers), an ability fires on it (ToroQuest's vampire bite), and a combat mod swings with every click
 * (Immersive Combat). Each listening to the click at a priority of its own decided who won by registration order, and a
 * combat mod that must see every click (it cancels vanilla's own attack) went on to swing with a click another mod had
 * already taken.
 * <p>
 * A mod registers a {@link Claimant} with a rank, on the client, during loading ({@link #register}). Each press of the
 * attack or use button in game (a world, no screen open) is offered to the claimants, highest rank first; the first
 * that claims it has acted on it, the press is cancelled (it never becomes vanilla's attack or use), and no other
 * claimant is asked. A mod that acts on every click, as a combat mod does, asks {@link #isClaimed} and leaves a claimed
 * press alone. A press nobody claims goes on as before, to vanilla and every other listener. Releases are never
 * claimed, so no button is left down.
 * <p>
 * Only the mouse: a key bound to attack or use on the keyboard is each mod's own (KeyInputEvent), as before.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = ImmersiveLibrary.MODID, value = Side.CLIENT)
public final class ClickClaims
{
	/** A player held fast (pinned, swallowed): their clicks are struggling before anything else. */
	public static final int STRUGGLE = 300;
	/**
	 * A player held (api.CrowdControl): every click is taken, after a struggle's and before any other, so a held player
	 * neither swings nor uses anything. The library's own claimant.
	 */
	public static final int HELD = 250;
	/** A selector or menu open in the world (picking a follower's target): its clicks before an ability's. */
	public static final int MENU = 200;
	/** An ability fired by a click on something (a bite): before anything unclaimed, such as a combat mod's swing. */
	public static final int ABILITY = 100;

	/** The two buttons a claim is about. */
	public enum Button
	{
		ATTACK, USE
	}

	/** A mod's claim on presses of the attack or use button. */
	public interface Claimant
	{
		/**
		 * Whether this press of {@code button} is this mod's; if so, it has acted on it already. Asked on the client, in
		 * game (a player and a world, no screen open), for each press until a claimant takes it. Claim only a press the
		 * player could mean for this (held fast, the selector open, a bite target under the crosshair): every press
		 * claimed is one no swing, use or interaction gets.
		 */
		boolean claim(Minecraft mc, Button button);
	}

	private static final class Entry
	{
		private final String id;
		private final int rank;
		private final Claimant claimant;
		/* Whether this claimant has thrown once: it is logged once, and asked no more */
		private boolean broken;

		private Entry(String id, int rank, Claimant claimant)
		{
			this.id = id;
			this.rank = rank;
			this.claimant = claimant;
		}
	}

	/* Highest rank first; equal ranks in the order registered */
	private static final List<Entry> CLAIMANTS = new ArrayList<>();

	/* The press claimed last, until the next mouse event */
	@Nullable
	private static MouseEvent claimed;

	private ClickClaims()
	{
	}

	/**
	 * Offers every press of the attack or use button to {@code claimant} from now on, after every claimant of a higher
	 * rank ({@link #STRUGGLE}, {@link #HELD}, {@link #MENU}, {@link #ABILITY}, or a number between). On the client, during loading. A
	 * second claimant with the same id is ignored.
	 */
	public static void register(String id, int rank, Claimant claimant)
	{
		int at = CLAIMANTS.size();
		for (int i = 0; i < CLAIMANTS.size(); i++)
		{
			Entry other = CLAIMANTS.get(i);
			if ( other.id.equals(id) ) return;
			if ( other.rank < rank && at == CLAIMANTS.size() ) at = i;
		}
		CLAIMANTS.add(at, new Entry(id, rank, claimant));
	}

	/** Whether a claimant took this press: a mod that acts on every click leaves it alone. */
	public static boolean isClaimed(MouseEvent event)
	{
		return event == claimed;
	}

	/** Lists every claimant in the log, in the order they are asked. */
	public static void logClaimants()
	{
		for (Entry entry : CLAIMANTS)
			ImmersiveLibrary.LOG.info("Click claimant: {} (rank {})", entry.id, entry.rank);
	}

	/* First of every listener on the click (registered with this mod, which the mods using it load after) */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onMouse(MouseEvent event)
	{
		claimed = null;
		if ( !event.isButtonstate() || event.getButton() < 0 || CLAIMANTS.isEmpty() ) return;
		Minecraft mc = Minecraft.getMinecraft();
		if ( mc.player == null || mc.world == null || mc.currentScreen != null ) return;
		Button button = button(mc, event.getButton() - 100);
		if ( button == null ) return;

		for (Entry entry : CLAIMANTS)
		{
			if ( entry.broken ) continue;
			boolean claims;
			try
			{
				claims = entry.claimant.claim(mc, button);
			} catch (RuntimeException e)
			{
				entry.broken = true;
				ImmersiveLibrary.LOG.error("Click claimant {} failed; it is asked no more", entry.id, e);
				continue;
			}
			if ( claims )
			{
				claimed = event;
				event.setCanceled(true);
				return;
			}
		}
	}

	/* The button a mouse key code (button less 100) is bound to, if attack or use */
	@Nullable
	private static Button button(Minecraft mc, int code)
	{
		if ( code == mc.gameSettings.keyBindAttack.getKeyCode() ) return Button.ATTACK;
		if ( code == mc.gameSettings.keyBindUseItem.getKeyCode() ) return Button.USE;
		return null;
	}
}
