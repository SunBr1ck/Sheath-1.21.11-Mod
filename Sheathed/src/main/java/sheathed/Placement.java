package sheathed;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.StringIdentifiable;

/**
 * Where a sheath sits. x/y/z are model pixels (16 = one block) from the pivot of the body part:
 * +x is the wearer's left, +y is down, +z is behind them. Angles are in degrees.
 */
public record Placement(Part part, float x, float y, float z, float turn, float lean, float tilt, float scale) {
	public static final Codec<Placement> CODEC = RecordCodecBuilder.create(i -> i.group(
			Part.CODEC.fieldOf("part").forGetter(Placement::part),
			Codec.FLOAT.fieldOf("x").forGetter(Placement::x),
			Codec.FLOAT.fieldOf("y").forGetter(Placement::y),
			Codec.FLOAT.fieldOf("z").forGetter(Placement::z),
			Codec.FLOAT.fieldOf("turn").forGetter(Placement::turn),
			Codec.FLOAT.fieldOf("lean").forGetter(Placement::lean),
			Codec.FLOAT.fieldOf("tilt").forGetter(Placement::tilt),
			Codec.FLOAT.fieldOf("scale").forGetter(Placement::scale)
	).apply(i, Placement::new));

	/** Keeps values sane no matter what a client sends. */
	public Placement clamped() {
		return new Placement(part, clamp(x, -12, 12, 0), clamp(y, -8, 24, 6), clamp(z, -12, 12, 0),
				clamp(turn, -180, 180, 0), clamp(lean, -180, 180, 0), clamp(tilt, -180, 180, 0), clamp(scale, 0.5F, 2, 1));
	}

	private static float clamp(float v, float min, float max, float fallback) {
		return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback;
	}

	/** Same spot, other end up. */
	public Placement flipped() {
		return new Placement(part, x, y, z, turn, lean, tilt > 0 ? tilt - 180 : tilt + 180, scale);
	}

	public Placement withScale(float newScale) {
		return new Placement(part, x, y, z, turn, lean, tilt, newScale);
	}

	/** The body part the sheath moves with. */
	public enum Part implements StringIdentifiable {
		BODY("body"), LEFT_LEG("left_leg"), RIGHT_LEG("right_leg");

		public static final Codec<Part> CODEC = StringIdentifiable.createCodec(Part::values);
		private final String id;

		Part(String id) {
			this.id = id;
		}

		@Override
		public String asString() {
			return id;
		}
	}

	public enum Preset {
		BACK_RIGHT("back_right", new Placement(Part.BODY, 0, 6, 3.6F, 0, 0, 45, 1)),
		BACK_LEFT("back_left", new Placement(Part.BODY, 0, 6, 4.8F, 0, 0, -45, 1)),
		BACK_STRAIGHT("back_straight", new Placement(Part.BODY, 0, 6, 6, 0, 0, 0, 1)),
		LOWER_BACK("lower_back", new Placement(Part.BODY, 0, 10.5F, 3.6F, 0, 0, 90, 1)),
		LEFT_HIP("left_hip", new Placement(Part.BODY, 5.5F, 11.5F, 0.5F, 90, 0, -60, 1)),
		RIGHT_HIP("right_hip", new Placement(Part.BODY, -5.5F, 11.5F, 0.5F, -90, 0, 60, 1)),
		LEFT_THIGH("left_thigh", new Placement(Part.LEFT_LEG, 3.6F, 4, 0, 90, 0, -10, 0.8F)),
		RIGHT_THIGH("right_thigh", new Placement(Part.RIGHT_LEG, -3.6F, 4, 0, -90, 0, 10, 0.8F)),
		CHEST("chest", new Placement(Part.BODY, 0, 6, -3.6F, 180, 0, 45, 0.8F));

		public final String id;
		public final Placement placement;

		Preset(String id, Placement placement) {
			this.id = id;
			this.placement = placement;
		}
	}
}
