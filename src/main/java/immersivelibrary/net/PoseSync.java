package immersivelibrary.net;

import java.util.Set;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.pose.PoseDef;
import immersivelibrary.pose.PoseLedger;
import immersivelibrary.pose.PoseNames;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Sends poses from the server to the players who can see the entity (Forge's tracking: the players its updates already
 * go to), and to a player who comes near it later the poses it is still in. Server thread only. Costs nothing while
 * nothing is posed; a sweep every five seconds drops what has ended.
 */
@Mod.EventBusSubscriber(modid = ImmersiveLibrary.MODID)
public final class PoseSync
{
	/** How often (ticks) holds that have passed and entities that are gone are dropped. */
	private static final int SWEEP_TICKS = 100;

	/** Per dimension, as entity ids are per world. */
	private static final java.util.Map<Integer, PoseLedger> LEDGERS = new java.util.HashMap<>();
	private static int sweep;

	private PoseSync()
	{
	}

	public static void start(Entity entity, String modId, String name, PoseDef def, int fadeIn, boolean toSelf)
	{
		ledger(entity.world, true).start(entity.getEntityId(), PoseNames.key(modId, name), def.parts, def.priority, fadeIn, def.maxTicks, entity.world.getTotalWorldTime());
		send(entity, new PoseMessage(entity.getEntityId(), modId, name, true, fadeIn, 0), toSelf);
	}

	public static void stop(Entity entity, String modId, String name, int fadeOut, boolean toSelf)
	{
		PoseLedger ledger = ledger(entity.world, false);
		if (ledger != null)
		{
			ledger.stop(entity.getEntityId(), PoseNames.key(modId, name));
		}
		send(entity, new PoseMessage(entity.getEntityId(), modId, name, false, fadeOut, 0), toSelf);
	}

	private static void send(Entity entity, PoseMessage message, boolean toSelf)
	{
		if (!(entity.world instanceof WorldServer))
		{
			return;
		}
		Set<? extends EntityPlayer> watching = ((WorldServer) entity.world).getEntityTracker().getTrackingPlayers(entity);
		for (EntityPlayer player : watching)
		{
			if (player != entity && player instanceof EntityPlayerMP && LibNetwork.hasLibrary((EntityPlayerMP) player))
			{
				LibNetwork.CHANNEL.sendTo(message, (EntityPlayerMP) player);
			}
		}
		if (toSelf && entity instanceof EntityPlayerMP && LibNetwork.hasLibrary((EntityPlayerMP) entity))
		{
			LibNetwork.CHANNEL.sendTo(message, (EntityPlayerMP) entity);
		}
	}

	/** A player comes near an entity: the poses it is still in, part way through. */
	@SubscribeEvent
	public static void onStartTracking(PlayerEvent.StartTracking event)
	{
		Entity target = event.getTarget();
		if (LEDGERS.isEmpty() || target == null || !(event.getEntityPlayer() instanceof EntityPlayerMP))
		{
			return;
		}
		PoseLedger ledger = ledger(target.world, false);
		EntityPlayerMP player = (EntityPlayerMP) event.getEntityPlayer();
		if (ledger == null || !LibNetwork.hasLibrary(player))
		{
			return;
		}
		long now = target.world.getTotalWorldTime();
		for (PoseLedger.Held held : ledger.playing(target.getEntityId(), now))
		{
			int colon = held.key.indexOf(':');
			LibNetwork.CHANNEL.sendTo(new PoseMessage(target.getEntityId(), held.key.substring(0, colon), held.key.substring(colon + 1), true, held.fadeIn, held.playedAt(now)), player);
		}
	}

	/*
	 * A respawned player keeps their entity id in a new body, and a player in another dimension keeps it too; their own
	 * client and everyone near drop the old body's poses (client.PoseEvents). Forgotten here too, so a late comer isn't
	 * sent a pose the player's earlier body was in, nor one from the dimension they left if they come straight back.
	 */
	@SubscribeEvent
	public static void onRespawn(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent event)
	{
		forget(event.player);
	}

	/*
	 * The new body is cloned from the old before it is spawned, and spawning it starts its watchers tracking it before
	 * PlayerRespawnEvent fires: forgotten here as well, so a watcher near a quick respawn isn't sent the dead body's poses.
	 */
	@SubscribeEvent
	public static void onClone(PlayerEvent.Clone event)
	{
		if (event.isWasDeath())
		{
			forget(event.getOriginal());
		}
	}

	@SubscribeEvent
	public static void onChangedDimension(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent event)
	{
		forget(event.player);
	}

	private static void forget(Entity entity)
	{
		if (entity == null)
		{
			return;
		}
		java.util.Iterator<PoseLedger> it = LEDGERS.values().iterator();
		while (it.hasNext())
		{
			PoseLedger ledger = it.next();
			ledger.forget(entity.getEntityId());
			if (ledger.isEmpty())
			{
				it.remove();
			}
		}
	}

	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END || LEDGERS.isEmpty() || ++sweep < SWEEP_TICKS)
		{
			return;
		}
		sweep = 0;
		java.util.Iterator<java.util.Map.Entry<Integer, PoseLedger>> it = LEDGERS.entrySet().iterator();
		while (it.hasNext())
		{
			java.util.Map.Entry<Integer, PoseLedger> entry = it.next();
			final WorldServer world = DimensionManager.getWorld(entry.getKey());
			if (world == null)
			{
				it.remove();
				continue;
			}
			entry.getValue().sweep(world.getTotalWorldTime(), id ->
			{
				Entity e = world.getEntityByID(id);
				return e != null && !e.isDead;
			});
			if (entry.getValue().isEmpty())
			{
				it.remove();
			}
		}
	}

	/** Forgets everything (the server stopping: a singleplayer world closed). */
	public static void clear()
	{
		LEDGERS.clear();
		sweep = 0;
	}

	private static PoseLedger ledger(World world, boolean make)
	{
		int dim = world.provider.getDimension();
		PoseLedger ledger = LEDGERS.get(dim);
		if (ledger == null && make)
		{
			ledger = new PoseLedger();
			LEDGERS.put(dim, ledger);
		}
		return ledger;
	}
}
