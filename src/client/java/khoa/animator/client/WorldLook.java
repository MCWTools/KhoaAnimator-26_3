package khoa.animator.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Sky / ground colour overrides read by the render mixins. Colours are 0..1 RGB; null means "no override". */
public final class WorldLook {
	public static volatile float[] sky;
	public static volatile float[] ground;
	/** Export pass: which layer is being rendered on its own. */
	public enum Pass { NONE, CHARACTERS, GROUNDS, SKY }
	public static volatile Pass pass = Pass.NONE;
	public static final float[] BLACK = {0, 0, 0};

	/** Characters and sky passes draw no terrain at all. */
	public static boolean hideTerrain() { return pass == Pass.CHARACTERS || pass == Pass.SKY; }
	public static boolean hideNpcs() { return pass == Pass.GROUNDS || pass == Pass.SKY; }
	private static final Identifier GROUND_ID = Identifier.fromNamespaceAndPath("khoa_animator", "ground_solid");
	private static DynamicTexture groundTex;
	private static int groundArgb;

	private WorldLook() {}

	public static void clear() { sky = null; ground = null; }

	/** Call outside any render pass (client tick): creates / recolours the ground texture. */
	public static void prepare() {
		float[] g = ground;
		if (g == null) return;
		Minecraft mc = Minecraft.getInstance();
		int argb = 0xFF000000 | (to8(g[0]) << 16) | (to8(g[1]) << 8) | to8(g[2]);
		if (groundTex == null) {
			groundTex = new DynamicTexture(() -> "khoa_animator ground", 16, 16, false);
			mc.getTextureManager().register(GROUND_ID, groundTex);
			groundArgb = 0;
		}
		if (argb != groundArgb) {
			NativeImage img = groundTex.getPixels();
			if (img != null) { img.fillRect(0, 0, 16, 16, argb); groundTex.upload(); }
			groundArgb = argb;
		}
	}

	/** Texture view that replaces the block atlas for terrain while a ground colour is set (render thread, inside a pass). */
	public static GpuTextureView groundView(GpuTextureView original) {
		return ground == null || groundTex == null || groundArgb == 0 ? original : groundTex.getTextureView();
	}

	private static int to8(float v) { return Math.max(0, Math.min(255, Math.round(v * 255f))); }
}
