package sheathed;

import java.util.EnumMap;
import java.util.Map;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public class Sheathed implements ModInitializer {
	public static final String MOD_ID = "sheathed";

	/** Saved with the player and sent to everyone who can see them. */
	public static final AttachmentType<SheathData> DATA = AttachmentRegistry.create(id("sheaths"), builder -> builder
			.persistent(SheathData.CODEC)
			.copyOnDeath()
			.syncWith(PacketCodecs.registryCodec(SheathData.CODEC), AttachmentSyncPredicate.all()));

	public static final Map<SheathType, Item> ITEMS = new EnumMap<>(SheathType.class);

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		for (SheathType type : SheathType.values()) {
			RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, id(type.itemId));
			Item item = new SheathItem(type, new Item.Settings().registryKey(key).maxCount(1));
			ITEMS.put(type, Registry.register(Registries.ITEM, key, item));
		}

		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> ITEMS.values().forEach(entries::add));

		PayloadTypeRegistry.playC2S().register(Payloads.Draw.ID, Payloads.Draw.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.TakeOff.ID, Payloads.TakeOff.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.Place.ID, Payloads.Place.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(Payloads.Draw.ID, (payload, context) ->
				SheathLogic.drawOrStow(context.player(), Payloads.typeAt(payload.type())));
		ServerPlayNetworking.registerGlobalReceiver(Payloads.TakeOff.ID, (payload, context) -> {
			SheathType type = Payloads.typeAt(payload.type());
			if (type != null) SheathLogic.takeOff(context.player(), type);
		});
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Place.ID, (payload, context) -> {
			SheathType type = Payloads.typeAt(payload.type());
			if (type != null) SheathLogic.place(context.player(), type, payload.placement());
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayerEntity player) SheathLogic.onDeath(player);
		});
	}
}
