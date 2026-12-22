package sheathed.client;

import java.util.EnumMap;
import java.util.Map;

import org.lwjgl.glfw.GLFW;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;

import sheathed.Payloads;
import sheathed.Placement;
import sheathed.SheathData;
import sheathed.SheathType;
import sheathed.Sheathed;

public class SheathedClient implements ClientModInitializer {
	/** Edits made in the placement screen that the server hasn't echoed back yet, so your own view never lags. */
	private static final Map<SheathType, Placement> PENDING = new EnumMap<>(SheathType.class);

	@Override
	public void onInitializeClient() {
		KeyBinding.Category category = KeyBinding.Category.create(Sheathed.id("main"));
		KeyBinding drawKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.sheathed.draw", GLFW.GLFW_KEY_R, category));
		KeyBinding screenKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.sheathed.screen", GLFW.GLFW_KEY_K, category));
		Map<SheathType, KeyBinding> typeKeys = new EnumMap<>(SheathType.class);

		for (SheathType type : SheathType.values()) {
			typeKeys.put(type, KeyBindingHelper.registerKeyBinding(
					new KeyBinding("key.sheathed.draw_" + type.id, GLFW.GLFW_KEY_UNKNOWN, category)));
		}

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) return;

			while (drawKey.wasPressed()) ClientPlayNetworking.send(new Payloads.Draw(-1));
			typeKeys.forEach((type, key) -> {
				while (key.wasPressed()) ClientPlayNetworking.send(new Payloads.Draw(type.ordinal()));
			});
			while (screenKey.wasPressed()) client.setScreen(new PlacementScreen());

			SheathData synced = data(client);
			PENDING.entrySet().removeIf(e -> e.getValue().equals(synced.placements().get(e.getKey())));
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(PENDING::clear));

		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer<?> playerRenderer) {
				helper.register(new SheathFeatureRenderer(playerRenderer));
			}
		});
	}

	public static SheathData data(MinecraftClient client) {
		return client.player == null ? SheathData.EMPTY : client.player.getAttachedOrElse(Sheathed.DATA, SheathData.EMPTY);
	}

	/** The local player's placement, including edits still on their way to the server. */
	public static Placement localPlacement(SheathData data, SheathType type) {
		Placement pending = PENDING.get(type);
		return pending != null ? pending : data.placement(type);
	}

	public static void preview(SheathType type, Placement placement) {
		PENDING.put(type, placement);
	}
}
