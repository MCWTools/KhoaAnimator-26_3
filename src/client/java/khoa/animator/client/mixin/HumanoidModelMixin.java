package khoa.animator.client.mixin;

import khoa.animator.client.npc.NpcPoseHolder;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies the timeline pose on top of the vanilla pose (body, armor and overlays share this model class). */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
	@Shadow @Final public ModelPart head;
	@Shadow @Final public ModelPart body;
	@Shadow @Final public ModelPart rightArm;
	@Shadow @Final public ModelPart leftArm;
	@Shadow @Final public ModelPart rightLeg;
	@Shadow @Final public ModelPart leftLeg;

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void khoaAnimator$apply(HumanoidRenderState state, CallbackInfo ci) {
		float[][] pose = ((NpcPoseHolder) state).khoaPose();
		if (pose == null) return;
		ModelPart[] parts = {null, body, head, rightArm, leftArm, rightLeg, leftLeg};
		for (int i = 1; i < parts.length; i++) {
			ModelPart m = parts[i];
			float[] v = pose[i];
			m.x += v[0] * 16f;
			m.y -= v[1] * 16f;
			m.z += v[2] * 16f;
			m.xRot += (float) Math.toRadians(v[3]);
			m.yRot += (float) Math.toRadians(v[4]);
			m.zRot += (float) Math.toRadians(v[5]);
			m.xScale *= v[6];
			m.yScale *= v[7];
			m.zScale *= v[8];
		}
	}
}
