package immersivelibrary.net;

import immersivelibrary.ImmersiveLibrary;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetworkManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.handshake.NetworkDispatcher;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * The library's one network channel. Only clients that have the library are ever sent anything on it, so anyone can
 * still join.
 */
public final class LibNetwork
{
	public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(ImmersiveLibrary.MODID);

	private LibNetwork()
	{
	}

	public static void register()
	{
		CHANNEL.registerMessage(FogMessage.Handler.class, FogMessage.class, 0, Side.CLIENT);
		CHANNEL.registerMessage(PoseMessage.Handler.class, PoseMessage.class, 1, Side.CLIENT);
		CHANNEL.registerMessage(FormMessage.Handler.class, FormMessage.class, 2, Side.CLIENT);
		CHANNEL.registerMessage(HoldMessage.Handler.class, HoldMessage.class, 3, Side.CLIENT);
	}

	/**
	 * True when the player's client has this library: a singleplayer or LAN host's own client always does; anyone
	 * else does when Forge's handshake listed it among their mods.
	 */
	public static boolean hasLibrary(EntityPlayerMP player)
	{
		if (player == null || player instanceof FakePlayer || player.connection == null)
		{
			return false;
		}
		NetworkManager manager = player.connection.getNetworkManager();
		if (manager == null)
		{
			return false;
		}
		if (manager.isLocalChannel())
		{
			return true;
		}
		NetworkDispatcher dispatcher = NetworkDispatcher.get(manager);
		return dispatcher != null && dispatcher.getModList().containsKey(ImmersiveLibrary.MODID);
	}
}
