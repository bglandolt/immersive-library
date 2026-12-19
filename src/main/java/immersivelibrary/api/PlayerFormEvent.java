package immersivelibrary.api;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * A player's body changed ({@link PlayerForms#body}): on the server when a form is given or taken, on each client when
 * it is told. Posted on Forge's event bus. A form's drawing drops what it kept for the player (the library's stand-ins
 * already go), and a mod whose rules follow a body (what it holds, rides, how fast it runs) sets them again.
 */
public class PlayerFormEvent extends PlayerEvent
{
	@Nullable
	private final String from;
	@Nullable
	private final String to;

	public PlayerFormEvent(EntityPlayer player, @Nullable String from, @Nullable String to)
	{
		super(player);
		this.from = from;
		this.to = to;
	}

	/** The body before ("modid:name"), or null: drawn as themselves. */
	@Nullable
	public String getFrom()
	{
		return this.from;
	}

	/** The body now, or null. */
	@Nullable
	public String getTo()
	{
		return this.to;
	}
}
