package immersivelibrary.net;

import io.netty.buffer.ByteBuf;
import immersivelibrary.api.Fog;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Server to client: show a source's fog, or let it go. A few bytes, sent only when something changes.
 * <p>
 * A fog that isn't plain ({@link Fog#isPlain}: exponential, a tint, or a colour or night share of its own) carries its
 * extra parts after the first version's bytes. A client with the first version reads what it knows and leaves the rest
 * (it draws the fog as linear fog of the same colour and thickness); a message from a first-version server has none,
 * and reads as a plain fog.
 */
public final class FogMessage implements IMessage
{
	public String source = "";
	/** Null: let the source's fog go. */
	public Fog fog;
	/** When letting go: fade ticks, below 0 for the fog's own. */
	public int releaseTicks = -1;

	public FogMessage()
	{
	}

	public static FogMessage request(String source, Fog fog)
	{
		FogMessage m = new FogMessage();
		m.source = source;
		m.fog = fog;
		return m;
	}

	public static FogMessage release(String source, int fadeTicks)
	{
		FogMessage m = new FogMessage();
		m.source = source;
		m.releaseTicks = fadeTicks;
		return m;
	}

	@Override
	public void fromBytes(ByteBuf buf)
	{
		this.source = ByteBufUtils.readUTF8String(buf);
		if (buf.readBoolean())
		{
			int colour = buf.readInt();
			float thickness = buf.readFloat();
			int fade = buf.readInt();
			this.fog = Fog.of(colour, thickness, fade);
			if (buf.readableBytes() >= 1 + 4 * 6)
			{
				int kind = buf.readUnsignedByte();
				float thickest = buf.readFloat();
				float colourShare = buf.readFloat();
				float nightShare = buf.readFloat();
				float tintRed = buf.readFloat();
				float tintGreen = buf.readFloat();
				float tintBlue = buf.readFloat();
				Fog.Kind[] kinds = Fog.Kind.values();
				this.fog = Fog.fromParts(kind < kinds.length ? kinds[kind] : Fog.Kind.LINEAR, colour, thickness, fade, thickest, colourShare, nightShare,
						tintRed, tintGreen, tintBlue);
			}
		}
		else
		{
			this.fog = null;
			this.releaseTicks = buf.readInt();
		}
	}

	@Override
	public void toBytes(ByteBuf buf)
	{
		ByteBufUtils.writeUTF8String(buf, this.source);
		buf.writeBoolean(this.fog != null);
		if (this.fog != null)
		{
			buf.writeInt(this.fog.colour());
			buf.writeFloat(this.fog.thickness());
			buf.writeInt(this.fog.fadeTicks());
			if (!this.fog.isPlain())
			{
				buf.writeByte(this.fog.kind().ordinal());
				buf.writeFloat(this.fog.thickestSight());
				buf.writeFloat(this.fog.colourShare());
				buf.writeFloat(this.fog.nightShare());
				buf.writeFloat(this.fog.tintRed());
				buf.writeFloat(this.fog.tintGreen());
				buf.writeFloat(this.fog.tintBlue());
			}
		}
		else
		{
			buf.writeInt(this.releaseTicks);
		}
	}

	public static final class Handler implements IMessageHandler<FogMessage, IMessage>
	{
		@Override
		public IMessage onMessage(FogMessage message, MessageContext ctx)
		{
			// Kept out of this class so a dedicated server never loads client classes.
			immersivelibrary.client.FogEvents.handle(message.source, message.fog, message.releaseTicks);
			return null;
		}
	}
}
