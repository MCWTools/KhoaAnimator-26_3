package khoa.animator.client.mixin;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import khoa.animator.client.WorldLook;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Ground colour: terrain is drawn with a solid-colour texture instead of the block atlas. */
@Mixin(LevelRenderer.class)
public abstract class LevelLookMixin {
	private static final String RENDER_GROUP = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/textures/GpuSampler;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Z)V";

	/** Characters / sky passes: skip terrain drawing (entities and the sky are drawn elsewhere). */
	@org.spongepowered.asm.mixin.injection.Redirect(method = "executeSolid", at = @At(value = "INVOKE", target = RENDER_GROUP))
	private void khoaAnimator$skipSolid(net.minecraft.client.renderer.chunk.ChunkSectionsToRender self, net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup group, com.mojang.renderpearl.api.commands.RenderPass pass, com.mojang.renderpearl.api.textures.GpuSampler sampler, GpuTextureView view, boolean flag) {
		if (!WorldLook.hideTerrain()) self.renderGroup(group, pass, sampler, WorldLook.groundView(view), flag);
	}

	@org.spongepowered.asm.mixin.injection.Redirect(method = "executeClassicTransparency", at = @At(value = "INVOKE", target = RENDER_GROUP))
	private void khoaAnimator$skipTrans(net.minecraft.client.renderer.chunk.ChunkSectionsToRender self, net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup group, com.mojang.renderpearl.api.commands.RenderPass pass, com.mojang.renderpearl.api.textures.GpuSampler sampler, GpuTextureView view, boolean flag) {
		if (!WorldLook.hideTerrain()) self.renderGroup(group, pass, sampler, WorldLook.groundView(view), flag);
	}

	@org.spongepowered.asm.mixin.injection.Redirect(method = "executeOit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderOit(Lcom/mojang/renderpearl/api/textures/GpuSampler;Lnet/minecraft/client/renderer/oit/OitStage;Lnet/minecraft/client/renderer/oit/OitRenderPassProvider$Parameters;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V"))
	private void khoaAnimator$oit(net.minecraft.client.renderer.chunk.ChunkSectionsToRender self, com.mojang.renderpearl.api.textures.GpuSampler sampler, net.minecraft.client.renderer.oit.OitStage stage, net.minecraft.client.renderer.oit.OitRenderPassProvider.Parameters params, GpuTextureView a, GpuTextureView b) {
		if (!WorldLook.hideTerrain()) self.renderOit(sampler, stage, params, WorldLook.groundView(a), b);
	}
}
