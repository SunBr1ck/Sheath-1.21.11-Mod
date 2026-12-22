package sheathed;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class SheathItem extends Item {
	private final SheathType type;

	public SheathItem(SheathType type, Settings settings) {
		super(settings);
		this.type = type;
	}

	/** Right-click puts the sheath on. */
	@Override
	public ActionResult use(World world, PlayerEntity user, Hand hand) {
		if (user instanceof ServerPlayerEntity player) {
			ItemStack held = player.getStackInHand(hand);
			return SheathLogic.equip(player, type, held) ? ActionResult.SUCCESS : ActionResult.FAIL;
		}

		return ActionResult.SUCCESS;
	}
}
