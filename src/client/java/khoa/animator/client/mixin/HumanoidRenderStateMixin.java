package khoa.animator.client.mixin;

import khoa.animator.client.npc.NpcPoseHolder;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HumanoidRenderState.class)
public abstract class HumanoidRenderStateMixin implements NpcPoseHolder {
	@Unique private float[][] khoaAnimator$pose;

	@Override public float[][] khoaPose() { return khoaAnimator$pose; }

	@Override public void khoaPose(float[][] pose) { khoaAnimator$pose = pose; }
}
