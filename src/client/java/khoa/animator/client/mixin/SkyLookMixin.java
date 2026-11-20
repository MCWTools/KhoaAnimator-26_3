package khoa.animator.client.mixin;

import khoa.animator.client.WorldLook;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sky colour override: flat colour sky (no sun/moon/stars) and matching fog. */
public abstract class SkyLookMixin {
	@Mixin(SkyRenderer.class)
	public abstract static class Sky {
		@Inject(method = "extractRenderState(Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/state/level/SkyRenderState;)V", at = @At("TAIL"))
		private void khoaAnimator$sky(ClientLevel level, float pt, Camera cam, SkyRenderState s, CallbackInfo ci) {
			float[] c = WorldLook.sky;
			if (c == null) return;
			s.skyColor = new Vector3f(c[0], c[1], c[2]);
			s.sunriseAndSunsetColor = new Vector4f(0, 0, 0, 0);
			s.starBrightness = 0f;
			s.rainBrightness = 0f;
			s.shouldRenderDarkDisc = false;
			s.sunAngle = 0.75f; // sun and moon below the horizon
			s.moonAngle = 0.75f;
		}
	}

	@Mixin(FogRenderer.class)
	public abstract static class Fog {
		@Inject(method = "computeFogColor", at = @At("TAIL"))
		private void khoaAnimator$fog(Camera cam, float pt, ClientLevel level, int d, float b, Vector4f out, CallbackInfo ci) {
			float[] c = WorldLook.sky;
			if (c != null) out.set(c[0], c[1], c[2], 1f);
		}
	}
}
