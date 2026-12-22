package sheathed;

import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;

/**
 * One sheath per kind of weapon. The last four numbers line the weapon's sprite up with the sheath
 * model: rotation in the sprite's plane, x/y offset in pixels, and size.
 */
public enum SheathType implements StringIdentifiable {
	SWORD("sword", "sword_scabbard", Placement.Preset.LEFT_HIP, -135, 0, 0, 0.9F,
			List.of("sword", "katana", "blade", "dagger", "rapier", "saber", "sabre", "cutlass", "claymore", "knife", "scimitar")),
	AXE("axe", "axe_holster", Placement.Preset.RIGHT_HIP, 45, 0, 0, 0.9F, List.of("axe", "battleaxe", "greataxe")),
	CROSSBOW("crossbow", "crossbow_holster", Placement.Preset.LOWER_BACK, -45, 0, 0, 0.95F, List.of("crossbow")),
	BOW("bow", "bow_sling", Placement.Preset.BACK_RIGHT, 45, 3, 0, 0.95F, List.of("bow", "longbow", "shortbow")),
	TRIDENT("trident", "trident_harness", Placement.Preset.BACK_LEFT, 45, 0, 0, 1.15F, List.of("trident")),
	MACE("mace", "mace_loop", Placement.Preset.RIGHT_THIGH, 45, 0, 0, 0.95F, List.of("mace", "hammer", "warhammer", "club", "flail", "morningstar")),
	SPEAR("spear", "spear_harness", Placement.Preset.BACK_STRAIGHT, 45, 0, 0, 1.15F, List.of("spear", "halberd", "glaive", "pike", "lance", "scythe"));

	public static final Codec<SheathType> CODEC = StringIdentifiable.createCodec(SheathType::values);
	/** Items carrying this key in minecraft:custom_data can never be sheathed. */
	public static final String BLOCK_KEY = "no_sheath";

	public final String id;
	public final String itemId;
	public final Placement defaultPlacement;
	public final float spriteRotation;
	public final float spriteX;
	public final float spriteY;
	public final float spriteScale;
	private final TagKey<Item> tag;
	private final List<String> keywords;

	SheathType(String id, String itemId, Placement.Preset preset, float spriteRotation, float spriteX, float spriteY,
			float spriteScale, List<String> keywords) {
		this.id = id;
		this.itemId = itemId;
		this.defaultPlacement = preset.placement;
		this.spriteRotation = spriteRotation;
		this.spriteX = spriteX;
		this.spriteY = spriteY;
		this.spriteScale = spriteScale;
		this.keywords = keywords;
		this.tag = TagKey.of(RegistryKeys.ITEM, Identifier.of(Sheathed.MOD_ID, "fits/" + id));
	}

	@Override
	public String asString() {
		return id;
	}

	/** The type a weapon belongs to, or null. Tags win; otherwise modded weapons are matched by name. */
	public static SheathType of(ItemStack stack) {
		if (stack.isEmpty()) return null;

		for (SheathType type : values()) {
			if (stack.isIn(type.tag)) return type;
		}

		if (stack.getMaxCount() != 1) return null;

		Identifier itemId = Registries.ITEM.getId(stack.getItem());
		if (itemId.getNamespace().equals("minecraft") || itemId.getNamespace().equals(Sheathed.MOD_ID)) return null;

		String[] words = itemId.getPath().split("[_/]");

		// Last word first, so "sword_hammer" counts as a hammer.
		for (int i = words.length - 1; i >= 0; i--) {
			for (SheathType type : values()) {
				if (type.keywords.contains(words[i])) return type;
			}
		}

		return null;
	}

	public static boolean isBlocked(ItemStack stack) {
		NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
		return data != null && data.copyNbt().contains(BLOCK_KEY);
	}
}
