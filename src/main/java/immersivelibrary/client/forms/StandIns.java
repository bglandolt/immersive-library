package immersivelibrary.client.forms;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

import immersivelibrary.api.Poses;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Stand-ins: the entities a form draws in a player's place (a wither skeleton, a werewolf, a sheep), never added to the
 * world. One per player and form, kept while the form is the player's body, so Mo' Bends, which keeps the animation of
 * each entity it draws, animates it smoothly from frame to frame; a new one in a new world, and dropped once the player
 * leaves the form or the world closes. Each takes the player's poses ({@link Poses}): Mo' Bends poses the stand-in as
 * the player's own moves pose the player.
 * <p>
 * The copying is the part every form shared: {@link #copyPose} (or its parts) each time the stand-in is drawn, and the
 * rest as the form needs it ({@link #copySwing}, {@link #copyActiveHand}, {@link #copyMotion}, {@link #copyEquipment}).
 */
@SideOnly(Side.CLIENT)
public final class StandIns
{
	/* Each player's stand-ins, by form (or any key a form's drawing chooses) */
	private static final Map<EntityPlayer, Map<String, EntityLivingBase>> STAND_INS = new WeakHashMap<>();

	private StandIns()
	{
	}

	/**
	 * The player's stand-in for this form ("modid:name"; or another key, for a second one such as the inventory
	 * screen's), made by {@code make} the first time and again in a new world. It takes the player's poses.
	 */
	@SuppressWarnings("unchecked")
	public static <T extends EntityLivingBase> T get(EntityPlayer player, String key, Function<World, T> make)
	{
		Map<String, EntityLivingBase> each = STAND_INS.computeIfAbsent(player, p -> new HashMap<>());
		EntityLivingBase standIn = each.get(key);
		if (standIn == null || standIn.world != player.world)
		{
			standIn = make.apply(player.world);
			each.put(key, standIn);
			Poses.poseAs(standIn, player);
		}
		return (T) standIn;
	}

	/** Drops the player's stand-in for this key: the next {@link #get} makes a new one. */
	public static void drop(EntityPlayer player, String key)
	{
		Map<String, EntityLivingBase> each = STAND_INS.get(player);
		if (each != null)
		{
			each.remove(key);
			if (each.isEmpty())
			{
				STAND_INS.remove(player);
			}
		}
	}

	/** Drops every stand-in (a world closed). */
	public static void clear()
	{
		STAND_INS.clear();
	}

	/**
	 * Where the player is and was, which way they face (body, head, look), how their legs swing, how old they are, how
	 * hurt or dying, on the ground or not, sneaking and sprinting: what any stand-in needs to stand and walk as the
	 * player does. A form that turns or ages its stand-in its own way takes the parts it needs instead
	 * ({@link #copyPlace}, {@link #copyTurn}, {@link #copyLimbs}).
	 */
	public static void copyPose(EntityPlayer from, EntityLivingBase to)
	{
		copyPlace(from, to);
		to.ticksExisted = from.ticksExisted;
		copyTurn(from, to);
		copyLimbs(from, to);
		to.hurtTime = from.hurtTime;
		to.maxHurtTime = from.maxHurtTime;
		to.deathTime = from.deathTime;
		to.onGround = from.onGround;
		to.setSneaking(from.isSneaking());
		to.setSprinting(from.isSprinting());
	}

	/** Where the player is, was last tick and was drawn from: the stand-in moves between them as the player does. */
	public static void copyPlace(EntityPlayer from, EntityLivingBase to)
	{
		to.setPosition(from.posX, from.posY, from.posZ);
		to.prevPosX = from.prevPosX;
		to.prevPosY = from.prevPosY;
		to.prevPosZ = from.prevPosZ;
		to.lastTickPosX = from.lastTickPosX;
		to.lastTickPosY = from.lastTickPosY;
		to.lastTickPosZ = from.lastTickPosZ;
	}

	/** Which way the player faces: their look, body and head, now and last tick. */
	public static void copyTurn(EntityPlayer from, EntityLivingBase to)
	{
		to.rotationYaw = from.rotationYaw;
		to.prevRotationYaw = from.prevRotationYaw;
		to.rotationPitch = from.rotationPitch;
		to.prevRotationPitch = from.prevRotationPitch;
		to.renderYawOffset = from.renderYawOffset;
		to.prevRenderYawOffset = from.prevRenderYawOffset;
		to.rotationYawHead = from.rotationYawHead;
		to.prevRotationYawHead = from.prevRotationYawHead;
	}

	/** How the player's legs swing as they walk. */
	public static void copyLimbs(EntityPlayer from, EntityLivingBase to)
	{
		to.limbSwing = from.limbSwing;
		to.limbSwingAmount = from.limbSwingAmount;
		to.prevLimbSwingAmount = from.prevLimbSwingAmount;
	}

	/** The arm's swing: an attack or a dig, as far through as the player's. */
	public static void copySwing(EntityPlayer from, EntityLivingBase to)
	{
		to.swingProgress = from.swingProgress;
		to.prevSwingProgress = from.prevSwingProgress;
		to.isSwingInProgress = from.isSwingInProgress;
	}

	/** The hand in use (a bow drawn, a shield up, food), so Mo' Bends poses it as it poses the player. */
	public static void copyActiveHand(EntityPlayer from, EntityLivingBase to)
	{
		if (from.isHandActive())
		{
			if (!to.isHandActive() || to.getActiveHand() != from.getActiveHand())
			{
				to.setActiveHand(from.getActiveHand());
			}
		}
		else if (to.isHandActive())
		{
			to.resetActiveHand();
		}
	}

	/** How fast the player moves, which Mo' Bends reads for a jump and a fall. */
	public static void copyMotion(EntityPlayer from, EntityLivingBase to)
	{
		to.motionX = from.motionX;
		to.motionY = from.motionY;
		to.motionZ = from.motionZ;
	}

	/** What the player holds and wears, each slot copied only when it changed. */
	public static void copyEquipment(EntityPlayer from, EntityLivingBase to)
	{
		for (EntityEquipmentSlot slot : EntityEquipmentSlot.values())
		{
			ItemStack equipped = from.getItemStackFromSlot(slot);
			if (!ItemStack.areItemStacksEqual(equipped, to.getItemStackFromSlot(slot)))
			{
				to.setItemStackToSlot(slot, equipped.copy());
			}
		}
	}
}
