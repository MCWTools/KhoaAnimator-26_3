package khoa.animator.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** The editor viewport camera ("editor camera"): independent of the player camera and of the scene camera object. */
public final class EditorCam {
	public static boolean active;
	public static boolean initialised;
	public static Vec3 pos = Vec3.ZERO;
	public static float yaw, pitch;
	/** When non-null the viewport shows this view instead (camera preview while playing). */
	public static boolean override;
	public static float fov;
	public static Vec3 oPos = Vec3.ZERO;
	public static float oYaw, oPitch;

	private EditorCam() {}

	public static void startFromPlayer(Minecraft mc) {
		Camera c = mc.gameRenderer.mainCamera();
		if (!initialised) {
			pos = c.position();
			yaw = c.yRot();
			pitch = c.xRot();
			initialised = true;
		}
		active = true;
	}

	public static void stop() { active = false; override = false; fov = 0; }

	public static Vec3 pos() { return override ? oPos : pos; }
	public static float yaw() { return override ? oYaw : yaw; }
	public static float pitch() { return override ? oPitch : pitch; }

	public static void look(double dx, double dy) {
		yaw += (float) dx * 0.15f;
		pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
	}

	/** Fly by the held keys; dt in seconds. */
	public static void fly(double dt, boolean fast) {
		double f = (key(com.mojang.blaze3d.platform.InputConstants.KEY_W) ? 1 : 0) - (key(com.mojang.blaze3d.platform.InputConstants.KEY_S) ? 1 : 0);
		double s = (key(com.mojang.blaze3d.platform.InputConstants.KEY_A) ? 1 : 0) - (key(com.mojang.blaze3d.platform.InputConstants.KEY_D) ? 1 : 0);
		double u = (key(com.mojang.blaze3d.platform.InputConstants.KEY_E) ? 1 : 0) - (key(com.mojang.blaze3d.platform.InputConstants.KEY_Q) ? 1 : 0);
		double sp = (fast ? 24 : 8) * dt;
		double yr = Math.toRadians(yaw), pr = Math.toRadians(pitch);
		double fx = -Math.sin(yr) * Math.cos(pr), fy = -Math.sin(pr), fz = Math.cos(yr) * Math.cos(pr);
		double sx = Math.cos(yr), sz = Math.sin(yr);
		pos = pos.add((fx * f + sx * s) * sp, (fy * f + u) * sp, (fz * f + sz * s) * sp);
	}

	private static boolean key(int k) { return com.mojang.blaze3d.platform.InputConstants.isKeyDown(k); }
}
