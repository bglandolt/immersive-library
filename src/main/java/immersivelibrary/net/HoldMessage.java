package immersivelibrary.net;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server to client: whether the client's own player (this entity) is held (api.CrowdControl). */
public final class HoldMessage implements IMessage
{
	public int entityId;
	public boolean held;

	public HoldMessage()
	{
	}

	public HoldMessage(int entityId, boolean held)
	{
		this.entityId = entityId;
		this.held = held;
	}

	@Override
	public void fromBytes(ByteBuf buf)
	{
		this.entityId = buf.readInt();
		this.held = buf.readBoolean();
	}

	@Override
	public void toBytes(ByteBuf buf)
	{
		buf.writeInt(this.entityId);
		buf.writeBoolean(this.held);
	}

	public static final class Handler implements IMessageHandler<HoldMessage, IMessage>
	{
		@Override
		public IMessage onMessage(HoldMessage message, MessageContext ctx)
		{
			// Kept out of this class so a dedicated server never loads client classes.
			immersivelibrary.client.control.HeldInput.handle(message);
			return null;
		}
	}
}
