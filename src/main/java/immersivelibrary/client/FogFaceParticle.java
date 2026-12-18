package immersivelibrary.client;

import immersivelibrary.api.FogFace;
import immersivelibrary.fog.FogFaceMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A face in the fog (api.FogFaces), drawn as a particle on the block atlas: in the world, behind whatever stands in
 * front of it, and greyed by the world's fog like everything else. It fades in by its own distance from the eyes too,
 * so it comes out of the fog the same way under a shader pack that draws its own, farther fog. Generalised from
 * ToroQuest Revamped's haunting fog faces (ParticleHauntFace), with every number now the face's own.
 */
@SideOnly(Side.CLIENT)
public final class FogFaceParticle extends Particle
{
	private final FogFace face;
	/** When it began to dissolve (its age), or -1 while it hasn't. */
	private int dissolvingSince = -1;

	FogFaceParticle(World world, double x, double y, double z, FogFace face, TextureAtlasSprite sprite)
	{
		super(world, x, y, z);
		this.face = face;
		float size = face.sizeMin() + this.rand.nextFloat() * (face.sizeMax() - face.sizeMin());
		/* Particle's scale: a tenth of a block from the middle to each edge per unit. */
		this.particleScale = size * 5.0F;
		this.particleMaxAge = face.lifeMin() + this.rand.nextInt(face.lifeMax() - face.lifeMin() + 1);
		this.particleGravity = 0.0F;
		this.canCollide = false;
		this.particleAlpha = 0.0F;
		this.setRBGColorF(1.0F, 1.0F, 1.0F);
		this.particleAngle = this.prevParticleAngle = (this.rand.nextFloat() - 0.5F) * 2.0F * face.tiltDegrees() * (float) Math.PI / 180.0F;
		this.setParticleTexture(sprite);
	}

	String owner()
	{
		return this.face.owner();
	}

	@Override
	public int getFXLayer()
	{
		return 1;
	}

	/** Drawn without writing depth (it is half there), but behind anything nearer. */
	@Override
	public boolean shouldDisableDepth()
	{
		return true;
	}

	@Override
	public void onUpdate()
	{
		this.prevPosX = this.posX;
		this.prevPosY = this.posY;
		this.prevPosZ = this.posZ;
		this.prevParticleAngle = this.particleAngle;
		Entity view = Minecraft.getMinecraft().getRenderViewEntity();
		float thick = FogFaceEvents.thickness(this.face);
		if (this.particleAge++ >= this.particleMaxAge || view == null || thick <= 0.0F
				|| (this.dissolvingSince >= 0 && this.particleAge - this.dissolvingSince >= this.face.dissolveTicks()))
		{
			this.setExpired();
			return;
		}
		Vec3d eye = view.getPositionEyes(1.0F);
		double dx = eye.x - this.posX, dy = eye.y - this.posY, dz = eye.z - this.posZ;
		double far = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (far < 1.0E-3D)
		{
			this.setExpired();
			return;
		}
		Vec3d look = view.getLook(1.0F);
		if (this.dissolvingSince < 0 && (far < this.face.tooNear() || FogFaceMath.lookedAt(look.x, look.y, look.z, -dx, -dy, -dz, this.face.lookedAtDegrees())))
		{
			this.dissolvingSince = this.particleAge;
		}
		if (this.face.drift() > 0.0D)
		{
			this.move(dx / far * this.face.drift(), dy / far * this.face.drift(), dz / far * this.face.drift());
		}
		this.particleAlpha = FogFaceMath.alpha(this.face.maxAlpha(), thick, this.particleAge, this.particleMaxAge, this.face.comeShare(), this.face.goShare(), far,
				this.face.emergeFar(), this.face.emergeNear(), this.dissolvingSince < 0 ? -1 : this.particleAge - this.dissolvingSince, this.face.dissolveTicks());
	}
}
