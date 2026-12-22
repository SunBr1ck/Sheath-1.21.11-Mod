package sheathed;

import net.minecraft.component.EnchantmentEffectComponentTypes;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.world.rule.GameRules;

/** All item movement happens here, on the server, so clients can't dupe or invent weapons. */
public final class SheathLogic {
	private SheathLogic() {
	}

	public static SheathData get(ServerPlayerEntity player) {
		return player.getAttachedOrElse(Sheathed.DATA, SheathData.EMPTY);
	}

	private static void set(ServerPlayerEntity player, SheathData data) {
		player.setAttached(Sheathed.DATA, data);
	}

	private static boolean canAct(ServerPlayerEntity player) {
		return player.isAlive() && !player.isSpectator();
	}

	public static boolean equip(ServerPlayerEntity player, SheathType type, ItemStack held) {
		if (!canAct(player)) return false;

		SheathData data = get(player);

		if (data.worn().containsKey(type)) {
			tell(player, "already_worn");
			return false;
		}

		ItemStack sheath = held.splitUnlessCreative(1, player);
		set(player, data.withWorn(type, new SheathData.Worn(sheath, ItemStack.EMPTY)));
		sound(player, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 1.0F);
		tell(player, "equipped");
		return true;
	}

	public static void takeOff(ServerPlayerEntity player, SheathType type) {
		if (!canAct(player)) return;

		SheathData data = get(player);
		SheathData.Worn worn = data.worn().get(type);
		if (worn == null) return;

		set(player, data.withWorn(type, null));
		player.getInventory().offerOrDrop(worn.sheath().copy());
		if (!worn.weapon().isEmpty()) player.getInventory().offerOrDrop(worn.weapon().copy());
		sound(player, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 0.8F);
	}

	/**
	 * The draw/stow key. Holding a weapon that has a sheath puts it away, swapping if that sheath is full.
	 * Otherwise draws from the given sheath, or from the last one used when type is null.
	 */
	public static void drawOrStow(ServerPlayerEntity player, SheathType type) {
		if (!canAct(player)) return;

		SheathData data = get(player);

		if (data.worn().isEmpty()) {
			tell(player, "none_worn");
			return;
		}

		ItemStack held = player.getMainHandStack();
		SheathType heldType = SheathType.of(held);

		if (heldType != null && data.worn().containsKey(heldType) && (type == null || type == heldType)) {
			stow(player, data, heldType, held);
			return;
		}

		SheathType from = type != null ? type : firstFull(data);
		SheathData.Worn worn = from == null ? null : data.worn().get(from);

		if (worn == null || worn.weapon().isEmpty()) {
			tell(player, "nothing_to_draw");
			return;
		}

		draw(player, data, from, worn, held);
	}

	private static SheathType firstFull(SheathData data) {
		SheathType last = data.last().orElse(null);
		if (last != null && hasWeapon(data, last)) return last;

		for (SheathType type : SheathType.values()) {
			if (hasWeapon(data, type)) return type;
		}

		return null;
	}

	private static boolean hasWeapon(SheathData data, SheathType type) {
		SheathData.Worn worn = data.worn().get(type);
		return worn != null && !worn.weapon().isEmpty();
	}

	private static void stow(ServerPlayerEntity player, SheathData data, SheathType type, ItemStack held) {
		if (SheathType.isBlocked(held)) {
			tell(player, "blocked");
			return;
		}

		SheathData.Worn worn = data.worn().get(type);
		player.clearActiveItem();
		set(player, data.withWorn(type, worn.withWeapon(held.copy())).withLast(type));
		player.setStackInHand(Hand.MAIN_HAND, worn.weapon().copy());
		sound(player, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 1.2F);
	}

	private static void draw(ServerPlayerEntity player, SheathData data, SheathType type, SheathData.Worn worn, ItemStack held) {
		player.clearActiveItem();

		if (!held.isEmpty()) {
			PlayerInventory inventory = player.getInventory();
			int slot = inventory.getEmptySlot();

			if (slot < 0) {
				tell(player, "no_room");
				return;
			}

			inventory.setStack(slot, held.copy());
		}

		player.setStackInHand(Hand.MAIN_HAND, worn.weapon().copy());
		set(player, data.withWorn(type, worn.withWeapon(ItemStack.EMPTY)).withLast(type));
		sound(player, SoundEvents.ITEM_ARMOR_EQUIP_CHAIN, 1.4F);
	}

	public static void place(ServerPlayerEntity player, SheathType type, Placement placement) {
		set(player, get(player).withPlacement(type, placement.clamped()));
	}

	/** Follows the keepInventory rule and Curse of Vanishing like normal inventory. Positions are kept either way. */
	public static void onDeath(ServerPlayerEntity player) {
		if (((ServerWorld) player.getEntityWorld()).getGameRules().getValue(GameRules.KEEP_INVENTORY)) return;

		SheathData data = get(player);
		if (data.worn().isEmpty()) return;

		set(player, data.withoutItems());

		for (SheathData.Worn worn : data.worn().values()) {
			dropOnDeath(player, worn.sheath());
			dropOnDeath(player, worn.weapon());
		}
	}

	private static void dropOnDeath(ServerPlayerEntity player, ItemStack stack) {
		if (stack.isEmpty() || EnchantmentHelper.hasAnyEnchantmentsWith(stack, EnchantmentEffectComponentTypes.PREVENT_EQUIPMENT_DROP)) return;
		player.dropItem(stack.copy(), true, false);
	}

	private static void tell(ServerPlayerEntity player, String key) {
		player.sendMessage(Text.translatable("message.sheathed." + key), true);
	}

	private static void sound(ServerPlayerEntity player, RegistryEntry<SoundEvent> sound, float pitch) {
		player.getEntityWorld().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundCategory.PLAYERS, 0.8F, pitch);
	}
}
