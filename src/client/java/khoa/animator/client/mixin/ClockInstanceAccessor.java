package khoa.animator.client.mixin;

import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientClockManager.ClientClockInstance.class)
public interface ClockInstanceAccessor {
	@Accessor("totalTicks") void khoaAnimator$setTotalTicks(long v);

	@Accessor("rate") void khoaAnimator$setRate(float v);

	@Accessor("rate") float khoaAnimator$getRate();

	@Accessor("partialTick") void khoaAnimator$setPartialTick(float v);
}
