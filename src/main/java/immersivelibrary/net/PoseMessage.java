package immersivelibrary.net;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server to client: an entity starts a pose (part way through, for a player who only now sees it) or stops one. */
public final class PoseMessage implements IMessage
{
	public int entityId;
	public String modId = "";
	public String name = "";
	public boolean start;
	public int fadeTicks;
	public int playedTicks;

	public PoseMessage()
	{
	}

	public PoseMessage(int entityId, String modId, String name, boolean start, int fadeTicks, int playedTicks)
	{
		this.entityId = entityId;
		this.modId = modId;
		this.name = name;
		this.start = start;
		this.fadeTicks = fadeTicks;
		this.playedTicks = playedTicks;
	}

	@Override
	public void fromBytes(ByteBuf buf)
	{
		this.entityId = buf.readInt();
		this.modId = ByteBufUtils.readUTF8String(buf);
		this.name = ByteBufUtils.readUTF8String(buf);
		this.start = buf.readBoolean();
		this.fadeTicks = buf.readShort();
		this.playedTicks = this.start ? buf.readInt() : 0;
	}

	@Override
	public void toBytes(ByteBuf buf)
	{
		buf.writeInt(this.entityId);
		ByteBufUtils.writeUTF8String(buf, this.modId);
		ByteBufUtils.writeUTF8String(buf, this.name);
		buf.writeBoolean(this.start);
		buf.writeShort(Math.max(0, Math.min(Short.MAX_VALUE, this.fadeTicks)));
		if (this.start)
		{
			buf.writeInt(this.playedTicks);
		}
	}

	public static final class Handler implements IMessageHandler<PoseMessage, IMessage>
	{
		@Override
		public IMessage onMessage(PoseMessage message, MessageContext ctx)
		{
			// Kept out of this class so a dedicated server never loads client classes.
			immersivelibrary.client.PoseEvents.handle(message);
			return null;
		}
	}
}
