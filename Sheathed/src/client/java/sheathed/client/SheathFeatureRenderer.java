package sheathed.client;

import java.util.Map;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;

import sheathed.Placement;
import sheathed.SheathData;
import sheathed.SheathType;
import sheathed.Sheathed;

/** Draws every worn sheath, and the weapon inside it, on a player's body. */
public class SheathFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
	public SheathFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
		super(context);
	}

	@Override
	public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (state.invisible || state.spectator || client.world == null) return;
		if (!(client.world.getEntityById(state.id) instanceof LivingEntity entity)) return;

		SheathData data = entity.getAttached(Sheathed.DATA);
		if (data == null) return;

		for (Map.Entry<SheathType, SheathData.Worn> entry : data.worn().entrySet()) {
			SheathType type = entry.getKey();
			Placement placement = entity == client.player ? SheathedClient.localPlacement(data, type) : data.placement(type);

			matrices.push();
			part(placement).applyTransform(matrices);
			matrices.translate(placement.x() / 16.0F, placement.y() / 16.0F, placement.z() / 16.0F);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(placement.turn()));
			// Player models are built upside down, so the extra 180 makes "up" mean up from here on.
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(placement.lean() + 180.0F));
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(placement.tilt()));
			matrices.scale(placement.scale(), placement.scale(), placement.scale());

			item(client, entity, entry.getValue().sheath(), ItemDisplayContext.NONE, matrices, queue, light, state.outlineColor);

			if (!entry.getValue().weapon().isEmpty()) {
				matrices.translate(type.spriteX / 16.0F, type.spriteY / 16.0F, 0.0F);
				matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(type.spriteRotation));
				matrices.scale(type.spriteScale, type.spriteScale, type.spriteScale);
				// The FIXED (item frame) view is used because it gives every weapon a flat, predictable
				// sprite, tridents and spears included. It faces backwards, hence the half turn.
				matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F));
				item(client, entity, entry.getValue().weapon(), ItemDisplayContext.FIXED, matrices, queue, light, state.outlineColor);
			}

			matrices.pop();
		}
	}

	private ModelPart part(Placement placement) {
		PlayerEntityModel model = getContextModel();
		return switch (placement.part()) {
			case BODY -> model.body;
			case LEFT_LEG -> model.leftLeg;
			case RIGHT_LEG -> model.rightLeg;
		};
	}

	private static void item(MinecraftClient client, LivingEntity entity, ItemStack stack, ItemDisplayContext context,
			MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int outline) {
		// Drawing is deferred, so each item needs a render state of its own.
		ItemRenderState itemState = new ItemRenderState();
		client.getItemModelManager().updateForLivingEntity(itemState, stack, context, entity);
		itemState.render(matrices, queue, light, OverlayTexture.DEFAULT_UV, outline);
	}
}
