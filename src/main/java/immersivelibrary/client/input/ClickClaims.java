package immersivelibrary.client.input;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.lwjgl.input.Keyboard;

import immersivelibrary.ImmersiveLibrary;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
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
 * The keyboard too (version 2), for claimants that ask for it ({@link #register(String, int, Claimant, boolean)}): a
 * player who has bound attack or use to a key gets the same ranks. Each press of that key in game is offered, highest
 * rank first, to the claimants that asked; the one that claims it has acted on it, and the press is spent before
 * vanilla reads it (the binding let go, its queued presses read), so it never becomes vanilla's attack or use. Forge's
 * KeyInputEvent can't be cancelled, so a mod that acts on every key press itself asks
 * {@link #isClaimed(InputEvent.KeyInputEvent)}. A claimant registered without it is asked about mouse presses only,
 * as in version 1, so a mod that still handles keys itself isn't asked twice about one press.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = ImmersiveLibrary.MODID, value = Side.CLIENT)
public final class ClickClaims
{
	/** Goes up by one when something is added here. 2: keyboard claims. */
	public static final int VERSION = 2;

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
		/* Whether it is asked about presses of a key bound to attack or use, as well as the mouse's */
		private final boolean keys;
		/* Whether this claimant has thrown once: it is logged once, and asked no more */
		private boolean broken;

		private Entry(String id, int rank, Claimant claimant, boolean keys)
		{
			this.id = id;
			this.rank = rank;
			this.claimant = claimant;
			this.keys = keys;
		}
	}

	/* Highest rank first; equal ranks in the order registered */
	private static final List<Entry> CLAIMANTS = new ArrayList<>();

	/* The press claimed last, until the next mouse event */
	@Nullable
	private static MouseEvent claimed;
	/* The key press claimed last, until the next key event */
	@Nullable
	private static InputEvent.KeyInputEvent claimedKey;

	private ClickClaims()
	{
	}

	/**
	 * Offers every press of the attack or use button to {@code claimant} from now on, after every claimant of a higher
	 * rank ({@link #STRUGGLE}, {@link #HELD}, {@link #MENU}, {@link #ABILITY}, or a number between). On the client, during loading. A
	 * second claimant with the same id is ignored. Mouse presses only: {@link #register(String, int, Claimant, boolean)}
	 * with {@code keys} true for a key bound to attack or use as well.
	 */
	public static void register(String id, int rank, Claimant claimant)
	{
		register(id, rank, claimant, false);
	}

	/**
	 * As {@link #register(String, int, Claimant)}; with {@code keys} true the claimant is also asked about each press of
	 * a key bound to attack or use, in the same order of ranks, and a press it claims is spent before vanilla reads it.
	 * A mod that moves its keyboard handling here deletes its own (a second copy would act on the same press twice).
	 * Version 2.
	 */
	public static void register(String id, int rank, Claimant claimant, boolean keys)
	{
		int at = CLAIMANTS.size();
		for (int i = 0; i < CLAIMANTS.size(); i++)
		{
			Entry other = CLAIMANTS.get(i);
			if ( other.id.equals(id) ) return;
			if ( other.rank < rank && at == CLAIMANTS.size() ) at = i;
		}
		CLAIMANTS.add(at, new Entry(id, rank, claimant, keys));
	}

	/** Whether a claimant took this press: a mod that acts on every click leaves it alone. */
	public static boolean isClaimed(MouseEvent event)
	{
		return event == claimed;
	}

	/**
	 * Whether a claimant took this key press (it is already spent): a mod that acts on every key press itself leaves it
	 * alone. Version 2.
	 */
	public static boolean isClaimed(InputEvent.KeyInputEvent event)
	{
		return event != null && event == claimedKey;
	}

	/** Lists every claimant in the log, in the order they are asked. */
	public static void logClaimants()
	{
		for (Entry entry : CLAIMANTS)
			ImmersiveLibrary.LOG.info("Click claimant: {} (rank {}{})", entry.id, entry.rank, entry.keys ? ", keys too" : "");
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

		if ( offer(mc, button, false) )
		{
			claimed = event;
			event.setCanceled(true);
		}
	}

	/*
	 * A key bound to attack or use: offered to the claimants that asked for keys. Forge fires this for each key event,
	 * after the binding has counted the press and before vanilla reads it (Minecraft.runTickKeyboard, then
	 * processKeyBinds), so a claimed press is spent here. First of every listener, as the mouse's.
	 */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onKey(InputEvent.KeyInputEvent event)
	{
		claimedKey = null;
		if ( !Keyboard.getEventKeyState() || Keyboard.isRepeatEvent() || CLAIMANTS.isEmpty() ) return;
		int key = Keyboard.getEventKey() == 0 ? Keyboard.getEventCharacter() + 256 : Keyboard.getEventKey();
		if ( key <= 0 ) return;
		Minecraft mc = Minecraft.getMinecraft();
		if ( mc.player == null || mc.world == null || mc.currentScreen != null ) return;
		KeyBinding binding = keyBinding(mc, key);
		if ( binding == null ) return;
		Button button = binding == mc.gameSettings.keyBindAttack ? Button.ATTACK : Button.USE;

		if ( offer(mc, button, true) )
		{
			claimedKey = event;
			KeyBinding.setKeyBindState(binding.getKeyCode(), false);
			while ( binding.isPressed() )
			{
				// each press read here is one vanilla never reads
			}
		}
	}

	/* Asks the claimants in order (for a key: only those that asked for keys); whether one claimed the press */
	private static boolean offer(Minecraft mc, Button button, boolean key)
	{
		for (Entry entry : CLAIMANTS)
		{
			if ( entry.broken || (key && !entry.keys) ) continue;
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
			if ( claims ) return true;
		}
		return false;
	}

	/* The attack or use binding a keyboard key is, with its modifier (Forge's key modifiers), or null */
	@Nullable
	private static KeyBinding keyBinding(Minecraft mc, int key)
	{
		if ( mc.gameSettings.keyBindAttack.isActiveAndMatches(key) ) return mc.gameSettings.keyBindAttack;
		if ( mc.gameSettings.keyBindUseItem.isActiveAndMatches(key) ) return mc.gameSettings.keyBindUseItem;
		return null;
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
