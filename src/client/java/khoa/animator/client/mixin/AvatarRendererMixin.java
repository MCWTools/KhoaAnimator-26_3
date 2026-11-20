package khoa.animator.client.mixin;

import khoa.animator.client.npc.NpcEntity;
import khoa.animator.client.npc.NpcPoseHolder;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void khoaAnimator$pose(Avatar entity, AvatarRenderState state, float pt, CallbackInfo ci) {
		((NpcPoseHolder) state).khoaPose(entity instanceof NpcEntity n ? n.pose : null);
	}

	/** Whole-NPC transform from the Root row: tilt (fall over) and scale. */
	@Inject(method = "scale(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At("TAIL"))
	private void khoaAnimator$root(AvatarRenderState state, com.mojang.blaze3d.vertex.PoseStack stack, CallbackInfo ci) {
		float[][] pose = ((NpcPoseHolder) state).khoaPose();
		if (pose == null) return;
		float[] v = pose[0];
		stack.rotateDegrees(com.mojang.math.Axis.XP, v[3]);
		stack.rotateDegrees(com.mojang.math.Axis.ZP, v[5]);
		stack.scale(v[6], v[7], v[8]);
	}
}
