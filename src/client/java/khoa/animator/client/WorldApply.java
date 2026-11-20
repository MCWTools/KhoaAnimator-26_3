package khoa.animator.client;

import khoa.animator.client.core.Project;
import khoa.animator.client.core.Track;
import khoa.animator.client.mixin.ClockInstanceAccessor;
import net.minecraft.client.ClientClockManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.clock.WorldClocks;

/** Applies world overrides (each property only while it has keys) to the client world. */
public final class WorldApply {
	private static boolean overriding;
	private static float savedRate = 1f;

	private WorldApply() {}

	private static ClientClockManager.ClientClockInstance clock(Minecraft mc) {
		if (mc.level == null) return null;
		var holder = mc.level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
		return (ClientClockManager.ClientClockInstance) mc.level.clockManager().getInstance(holder);
	}

	public static long currentTime() {
		var c = clock(Minecraft.getInstance());
		return c == null ? 0 : c.totalTicks();
	}

	public static void update(Minecraft mc, Project p) {
		Project.Group w = p.group("World", "world");
		Track sk = w.find("Sky color"), gr = w.find("Ground color");
		WorldLook.sky = sk == null || sk.keys.isEmpty() ? null : sk.eval(p.playhead);
		WorldLook.ground = gr == null || gr.keys.isEmpty() ? null : gr.eval(p.playhead);
		switch (WorldLook.pass) {
			case CHARACTERS -> { WorldLook.sky = WorldLook.BLACK; WorldLook.ground = WorldLook.BLACK; }
			case GROUNDS -> WorldLook.sky = WorldLook.BLACK;
			case SKY -> WorldLook.ground = null;
			default -> { }
		}
		WorldLook.prepare();
		Track t = w.find("Time of day");
		var c = clock(mc);
		if (c == null) return;
		ClockInstanceAccessor acc = (ClockInstanceAccessor) c;
		if (t == null || t.keys.isEmpty()) { releaseClock(); return; }
		if (!overriding) { savedRate = acc.khoaAnimator$getRate(); overriding = true; }
		float v = t.eval(p.playhead)[0];
		long base = c.totalTicks() / 24000 * 24000;
		acc.khoaAnimator$setTotalTicks(base + (long) v);
		acc.khoaAnimator$setPartialTick(0f);
		acc.khoaAnimator$setRate(0f);
	}

	public static void release() {
		WorldLook.clear();
		WorldLook.pass = WorldLook.Pass.NONE;
		releaseClock();
	}

	private static void releaseClock() {
		if (!overriding) return;
		overriding = false;
		var c = clock(Minecraft.getInstance());
		if (c != null) ((ClockInstanceAccessor) c).khoaAnimator$setRate(savedRate == 0f ? 1f : savedRate);
	}
}
