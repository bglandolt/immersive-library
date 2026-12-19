package immersivelibrary.api;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Client: a moment in a player's drawing, cued by some mod ({@link PlayerForms#cue}): a wing beat. The mod that draws the
 * player's form or attachment shows it if the cue is one of its own ("modid:name"). Posted on Forge's event bus.
 */
public class PlayerFormCueEvent extends PlayerEvent
{
	private final String cue;

	public PlayerFormCueEvent(EntityPlayer player, String cue)
	{
		super(player);
		this.cue = cue;
	}

	/** The cue ("modid:name"). */
	public String getCue()
	{
		return this.cue;
	}
}
