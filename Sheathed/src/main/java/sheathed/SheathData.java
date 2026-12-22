package sheathed;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.item.ItemStack;

/** Everything the mod stores on a player. Never edited in place: each change makes a new copy, which is what triggers syncing. */
public record SheathData(Map<SheathType, Worn> worn, Map<SheathType, Placement> placements, Optional<SheathType> last) {
	public static final SheathData EMPTY = new SheathData(Map.of(), Map.of(), Optional.empty());

	public static final Codec<SheathData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.unboundedMap(SheathType.CODEC, Worn.CODEC).optionalFieldOf("worn", Map.of()).forGetter(SheathData::worn),
			Codec.unboundedMap(SheathType.CODEC, Placement.CODEC).optionalFieldOf("placements", Map.of()).forGetter(SheathData::placements),
			SheathType.CODEC.optionalFieldOf("last").forGetter(SheathData::last)
	).apply(i, SheathData::new));

	public Placement placement(SheathType type) {
		return placements.getOrDefault(type, type.defaultPlacement);
	}

	/** Pass null to take the sheath off. */
	public SheathData withWorn(SheathType type, Worn value) {
		return new SheathData(changed(worn, type, value), placements, last);
	}

	public SheathData withPlacement(SheathType type, Placement value) {
		return new SheathData(worn, changed(placements, type, value), last);
	}

	public SheathData withLast(SheathType type) {
		return new SheathData(worn, placements, Optional.of(type));
	}

	public SheathData withoutItems() {
		return new SheathData(Map.of(), placements, Optional.empty());
	}

	private static <V> Map<SheathType, V> changed(Map<SheathType, V> map, SheathType type, V value) {
		EnumMap<SheathType, V> copy = new EnumMap<>(SheathType.class);
		copy.putAll(map);
		if (value == null) copy.remove(type);
		else copy.put(type, value);
		return copy;
	}

	/** A sheath being worn and the weapon inside it (which may be empty). */
	public record Worn(ItemStack sheath, ItemStack weapon) {
		public static final Codec<Worn> CODEC = RecordCodecBuilder.create(i -> i.group(
				ItemStack.OPTIONAL_CODEC.fieldOf("sheath").forGetter(Worn::sheath),
				ItemStack.OPTIONAL_CODEC.optionalFieldOf("weapon", ItemStack.EMPTY).forGetter(Worn::weapon)
		).apply(i, Worn::new));

		public Worn withWeapon(ItemStack stack) {
			return new Worn(sheath, stack);
		}
	}
}
