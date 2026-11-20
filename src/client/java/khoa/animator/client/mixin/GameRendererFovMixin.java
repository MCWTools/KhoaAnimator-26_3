package khoa.animator.client.mixin;

import khoa.animator.client.EditorCam;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Camera preview: the scene camera FOV replaces the player FOV. */
@Mixin(Camera.class)
public abstract class GameRendererFovMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void khoaAnimator$fov(float partial, CallbackInfoReturnable<Float> cir) {
		if (EditorCam.active && EditorCam.fov > 0) cir.setReturnValue(EditorCam.fov);
	}
}
