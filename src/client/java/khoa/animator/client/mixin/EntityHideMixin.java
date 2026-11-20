package khoa.animator.client.mixin;

import khoa.animator.client.ExportManager;
import khoa.animator.client.npc.NpcEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** While exporting, only the animator's NPCs are drawn (no mobs, items or other players in the scene). */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityHideMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private <E extends Entity> void khoaAnimator$only(E entity, Frustum f, double x, double y, double z, float pt, CallbackInfoReturnable<Boolean> cir) {
		if (ExportManager.running() && !(entity instanceof NpcEntity)) cir.setReturnValue(false);
	}
}
