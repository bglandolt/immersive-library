package immersivelibrary.client;

import immersivelibrary.api.Poses;
import immersivelibrary.pose.PoseStore;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Moves the client's poses (api.Poses) on each tick, and drops them for entities that are gone and on leaving a world.
 * Costs nothing while no entity is posed.
 */
public final class PoseEvents
{
	/** How often (ticks) poses of entities no longer in the world are dropped. */
	private static final int SWEEP_TICKS = 20;

	private int sweep;

	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END)
		{
			return;
		}
		PoseStore store = Poses.clientStore();
		if (store.size() == 0)
		{
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		final World world = mc.world;
		if (world == null)
		{
			store.clear();
			return;
		}
		if (mc.isGamePaused())
		{
			return;
		}
		store.tick();
		if (++this.sweep >= SWEEP_TICKS)
		{
			this.sweep = 0;
			store.retain(id -> world.getEntityByID(id) != null);
		}
	}

	@SubscribeEvent
	public void onWorldUnload(WorldEvent.Unload event)
	{
		if (event.getWorld().isRemote)
		{
			Poses.clientStore().clear();
		}
	}
}
