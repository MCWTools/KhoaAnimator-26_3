package khoa.animator.client.mixin;

import khoa.animator.client.EditorScreen;
import khoa.animator.client.ExportManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No HUD (hotbar, health, crosshair...) while editing or in rendered frames. Screens are drawn by Gui, not Hud, so the editor stays visible. */
@Mixin(Hud.class)
public abstract class GuiMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"), cancellable = true)
	private void khoaAnimator$noHud(GuiGraphicsExtractor g, DeltaTracker dt, CallbackInfo ci) {
		if (ExportManager.running() || EditorScreen.active != null) ci.cancel();
	}

	/** The first-person hand and held item are not part of the scene either. */
	@Mixin(net.minecraft.client.renderer.GameRenderer.class)
	public abstract static class Hand {
		@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
		private void khoaAnimator$noHand(net.minecraft.client.renderer.state.level.CameraRenderState c, net.minecraft.client.renderer.state.level.PlayerRenderState p, com.mojang.renderpearl.api.textures.GpuTextureView v, CallbackInfo ci) {
			if (ExportManager.running() || EditorScreen.active != null) ci.cancel();
		}
	}
}
