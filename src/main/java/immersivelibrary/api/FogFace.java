package immersivelibrary.api;

import java.util.Arrays;

/**
 * How a face in the fog looks and moves: what a mod hands {@link FogFaces} to bring one out. Pure data, with defaults
 * that suit a face some blocks across seen at the edge of sight; change only what differs. The mod supplies the
 * pictures and decides when a face comes; the library draws it, fades it with the fog, moves it and ends it.
 *
 * <p>A face comes out of the fog as it nears ({@link #emerge}), drifts straight toward the viewer's eyes, and
 * dissolves at the end of its life, when it comes too near, or soon after the viewer looks straight at it (unless
 * {@link #lookedAtDegrees} is 0). It is see-through ({@link #maxAlpha}), drawn behind whatever stands in front of it,
 * and greyed by the world's fog like everything else.</p>
 */
public final class FogFace
{
	String owner = "";
	String[] sprites = new String[0];
	float sizeMin = 3.6F;
	float sizeMax = 4.8F;
	int lifeMin = 160;
	int lifeMax = 220;
	float comeShare = 0.25F;
	float goShare = 0.3F;
	float maxAlpha = 0.5F;
	double emergeFar = 20.0D;
	double emergeNear = 11.0D;
	double drift = 0.045D;
	double tooNear = 6.0D;
	float lookedAtDegrees = 10.0F;
	int dissolveTicks = 30;
	float tiltDegrees = 10.0F;
	Strength strength;
	double placeNear = 12.0D;
	double placeFar = 15.0D;
	float sideMin = 25.0F;
	float sideMax = 55.0F;
	double low = 0.0D;
	double high = 1.5D;

	/** How thick the fog a face belongs to is now, 0-1: the face fades with it, and goes when it is 0. */
	@FunctionalInterface
	public interface Strength
	{
		float now();
	}

	/**
	 * A face for {@code owner} (a mod's own id for its faces, such as "toroquest:haunt": {@link FogFaces#count} counts
	 * by it) drawn with one of {@code sprites}, picked at random: names declared with {@link FogFaces#declareSprites}.
	 */
	public static FogFace of(String owner, String... sprites)
	{
		FogFace face = new FogFace();
		face.owner = owner == null ? "" : owner;
		face.sprites = sprites == null ? new String[0] : sprites.clone();
		return face;
	}

	/** How wide, in blocks, at least and at most. */
	public FogFace size(float min, float max)
	{
		this.sizeMin = Math.max(0.1F, min);
		this.sizeMax = Math.max(this.sizeMin, max);
		return this;
	}

	/** How long it lasts (ticks), at least and at most, and the shares of that spent coming out and going. */
	public FogFace life(int min, int max, float comeShare, float goShare)
	{
		this.lifeMin = Math.max(1, min);
		this.lifeMax = Math.max(this.lifeMin, max);
		this.comeShare = clamp01(comeShare);
		this.goShare = clamp01(goShare);
		return this;
	}

	/** How solid at most, 0-1 (the sprite's own alpha multiplies it). */
	public FogFace maxAlpha(float alpha)
	{
		this.maxAlpha = clamp01(alpha);
		return this;
	}

	/** It comes out of the fog as it nears: not at all from {@code far} blocks, in full from {@code near}. */
	public FogFace emerge(double far, double near)
	{
		this.emergeFar = Math.max(0.0D, far);
		this.emergeNear = Math.max(0.0D, Math.min(near, this.emergeFar));
		return this;
	}

	/** How fast it drifts toward the eyes (blocks a tick; 0: it stays where it is). */
	public FogFace drift(double blocksPerTick)
	{
		this.drift = Math.max(0.0D, blocksPerTick);
		return this;
	}

	/**
	 * It dissolves over {@code dissolveTicks} once it is {@code tooNear} blocks from the eyes, or once the viewer looks
	 * within {@code lookedAtDegrees} of it (0: looking at it does nothing).
	 */
	public FogFace dissolve(double tooNear, float lookedAtDegrees, int dissolveTicks)
	{
		this.tooNear = Math.max(0.0D, tooNear);
		this.lookedAtDegrees = Math.max(0.0F, Math.min(90.0F, lookedAtDegrees));
		this.dissolveTicks = Math.max(1, dissolveTicks);
		return this;
	}

	/** A slight tilt either way, held as it comes (degrees at most). */
	public FogFace tilt(float degrees)
	{
		this.tiltDegrees = Math.max(0.0F, Math.min(45.0F, degrees));
		return this;
	}

	/**
	 * The fog it belongs to, read each tick. Unset: the library's own fog, as mods asked for it through {@link FogApi}
	 * (all of it, mixed). A mod whose fog is its own passes its thickness here.
	 */
	public FogFace strength(Strength strength)
	{
		this.strength = strength;
		return this;
	}

	/**
	 * Where {@link FogFaces#spawn} puts it: {@code near} to {@code far} blocks off, {@code sideMin} to {@code sideMax}
	 * degrees to either side of where the viewer looks (the edge of sight), its middle {@code low} to {@code high}
	 * blocks above the eyes.
	 */
	public FogFace placement(double near, double far, float sideMin, float sideMax, double low, double high)
	{
		this.placeNear = Math.max(0.0D, near);
		this.placeFar = Math.max(this.placeNear, far);
		this.sideMin = Math.max(0.0F, Math.min(180.0F, sideMin));
		this.sideMax = Math.max(this.sideMin, Math.min(180.0F, sideMax));
		this.low = low;
		this.high = Math.max(low, high);
		return this;
	}

	/** A copy, so a face out in the world keeps what it was made with. */
	public FogFace copy()
	{
		FogFace c = new FogFace();
		c.owner = this.owner;
		c.sprites = this.sprites.clone();
		c.sizeMin = this.sizeMin;
		c.sizeMax = this.sizeMax;
		c.lifeMin = this.lifeMin;
		c.lifeMax = this.lifeMax;
		c.comeShare = this.comeShare;
		c.goShare = this.goShare;
		c.maxAlpha = this.maxAlpha;
		c.emergeFar = this.emergeFar;
		c.emergeNear = this.emergeNear;
		c.drift = this.drift;
		c.tooNear = this.tooNear;
		c.lookedAtDegrees = this.lookedAtDegrees;
		c.dissolveTicks = this.dissolveTicks;
		c.tiltDegrees = this.tiltDegrees;
		c.strength = this.strength;
		c.placeNear = this.placeNear;
		c.placeFar = this.placeFar;
		c.sideMin = this.sideMin;
		c.sideMax = this.sideMax;
		c.low = this.low;
		c.high = this.high;
		return c;
	}

	public String owner()
	{
		return this.owner;
	}

	public String[] sprites()
	{
		return this.sprites.clone();
	}

	// Read by the library as it draws the face.
	public float sizeMin() { return this.sizeMin; }
	public float sizeMax() { return this.sizeMax; }
	public int lifeMin() { return this.lifeMin; }
	public int lifeMax() { return this.lifeMax; }
	public float comeShare() { return this.comeShare; }
	public float goShare() { return this.goShare; }
	public float maxAlpha() { return this.maxAlpha; }
	public double emergeFar() { return this.emergeFar; }
	public double emergeNear() { return this.emergeNear; }
	public double drift() { return this.drift; }
	public double tooNear() { return this.tooNear; }
	public float lookedAtDegrees() { return this.lookedAtDegrees; }
	public int dissolveTicks() { return this.dissolveTicks; }
	public float tiltDegrees() { return this.tiltDegrees; }
	public Strength strength() { return this.strength; }
	public double placeNear() { return this.placeNear; }
	public double placeFar() { return this.placeFar; }
	public float sideMin() { return this.sideMin; }
	public float sideMax() { return this.sideMax; }
	public double low() { return this.low; }
	public double high() { return this.high; }

	@Override
	public String toString()
	{
		return "FogFace[" + this.owner + " " + Arrays.toString(this.sprites) + "]";
	}

	private static float clamp01(float f)
	{
		return f < 0.0F ? 0.0F : f > 1.0F ? 1.0F : f;
	}
}
