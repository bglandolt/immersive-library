package immersivelibrary.net;

import java.util.ArrayList;
import java.util.List;

import immersivelibrary.forms.FormGrants;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server to client: every form a player has now, each with its priority (none: drawn as themselves). */
public final class FormMessage implements IMessage
{
	/* More than any player is ever given; a longer list is cut here */
	private static final int MOST_FORMS = 64;

	public int entityId;
	public List<String> forms = new ArrayList<>();
	public List<Integer> priorities = new ArrayList<>();

	public FormMessage()
	{
	}

	public FormMessage(int entityId, FormGrants grants)
	{
		this.entityId = entityId;
		for (FormGrants.Grant grant : grants.grants())
		{
			this.forms.add(grant.form);
			this.priorities.add(grant.priority);
		}
	}

	@Override
	public void fromBytes(ByteBuf buf)
	{
		this.entityId = buf.readInt();
		int count = Math.min(buf.readUnsignedByte(), MOST_FORMS);
		for (int i = 0; i < count; i++)
		{
			this.forms.add(ByteBufUtils.readUTF8String(buf));
			this.priorities.add(buf.readInt());
		}
	}

	@Override
	public void toBytes(ByteBuf buf)
	{
		buf.writeInt(this.entityId);
		int count = Math.min(this.forms.size(), MOST_FORMS);
		buf.writeByte(count);
		for (int i = 0; i < count; i++)
		{
			ByteBufUtils.writeUTF8String(buf, this.forms.get(i));
			buf.writeInt(this.priorities.get(i));
		}
	}

	public static final class Handler implements IMessageHandler<FormMessage, IMessage>
	{
		@Override
		public IMessage onMessage(FormMessage message, MessageContext ctx)
		{
			// Kept out of this class so a dedicated server never loads client classes.
			immersivelibrary.client.forms.FormEvents.handle(message);
			return null;
		}
	}
}
