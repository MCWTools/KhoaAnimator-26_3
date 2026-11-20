package khoa.animator.client.mixin;

import khoa.animator.client.EditorCam;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the editor is open the render camera follows the editor camera instead of the player. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow private boolean detached;
	@Shadow protected abstract void setPosition(Vec3 position);
	@Shadow protected abstract void setRotation(float yRot, float xRot);

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void khoaAnimator$editorCamera(float partialTicks, CallbackInfo ci) {
		if (!EditorCam.active) return;
		this.detached = true;
		this.setRotation(EditorCam.yaw(), EditorCam.pitch());
		this.setPosition(EditorCam.pos());
	}
}
