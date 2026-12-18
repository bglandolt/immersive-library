package immersivelibrary.client.forms;

import immersivelibrary.api.PlayerFormEvent;
import immersivelibrary.api.PlayerForms;
import immersivelibrary.forms.FormGrants;
import immersivelibrary.net.FormMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The client's side of player forms: what the server says each player has, a change of body told to the mods
 * ({@link PlayerFormEvent}), and the stand-ins of a body a player has left dropped.
 */
@SideOnly(Side.CLIENT)
public final class FormEvents
{
	/** How often (ticks) the forms of players no longer in the world are dropped. */
	private static final int SWEEP_TICKS = 100;

	private int sweep;

	/** On the main thread, as every message. */
	public static void handle(final FormMessage message)
	{
		Minecraft.getMinecraft().addScheduledTask(() -> told(message));
	}

	private static void told(FormMessage message)
	{
		FormGrants grants = FormGrants.of(message.forms, message.priorities, message.values);
		String before = PlayerForms.fromServer(message.entityId, grants);
		World world = Minecraft.getMinecraft().world;
		Entity entity = world == null ? null : world.getEntityByID(message.entityId);
		if (entity instanceof EntityPlayer)
		{
			String after = PlayerForms.body((EntityPlayer) entity);
			if (before == null ? after != null : !before.equals(after))
			{
				if (before != null)
				{
					StandIns.drop((EntityPlayer) entity, before);
				}
				MinecraftForge.EVENT_BUS.post(new PlayerFormEvent((EntityPlayer) entity, before, after));
			}
		}
	}

	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END || ++this.sweep < SWEEP_TICKS)
		{
			return;
		}
		this.sweep = 0;
		final World world = Minecraft.getMinecraft().world;
		if (world != null)
		{
			PlayerForms.sweepClient(id -> world.getEntityByID(id) != null);
		}
	}

	@SubscribeEvent
	public void onWorldUnload(WorldEvent.Unload event)
	{
		if (event.getWorld().isRemote)
		{
			PlayerForms.clear(true);
			StandIns.clear();
		}
	}
}
