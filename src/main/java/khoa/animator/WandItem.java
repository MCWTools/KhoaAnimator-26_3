package khoa.animator;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class WandItem extends Item {
	public WandItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			Animator.onWandUse.run();
		}
		return InteractionResult.SUCCESS;
	}

	/** Right-clicking a block must open the editor too (vanilla calls useOn before use). */
	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		if (ctx.getLevel().isClientSide()) Animator.onWandUse.run();
		return InteractionResult.SUCCESS;
	}
}
