package khoa.animator.client;

import khoa.animator.Animator;
import khoa.animator.client.core.Ease;
import khoa.animator.client.core.Project;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Path;

public class AnimatorClient implements ClientModInitializer {
	public static final org.slf4j.Logger LOGGER = Animator.LOGGER;
	private static boolean openNext;
	private static int testStage = -1;
	private static int shotDelay;
	private static boolean autoDone;
	private static int bootTicks;
	private static int sceneStage = -1;
	private static int toolStage = -1, toolWait;

	/** Drives the viewport tools (place on block, select, gizmo drag) without a mouse and takes screenshots. */
	private static void toolTest(Minecraft mc) {
		if (toolStage < 0) return;
		Project p = EditorScreen.PROJECT;
		EditorScreen s = EditorScreen.active;
		if (toolStage == 0) {
			p.groups.clear(); p.group("Camera", "camera"); p.group("World", "world");
			mc.setScreenAndShow(new EditorScreen());
			toolStage = 1; toolWait = 8;
			return;
		}
		if (s == null) { toolStage = -1; return; }
		if (--toolWait > 0) return;
		if (toolStage == 1) {
			Vec3 pp = mc.player.position();
			EditorCam.pos = new Vec3(pp.x, pp.y + 3.0, pp.z);
			EditorCam.yaw = 0f; EditorCam.pitch = 40f;
			toolStage = 2; toolWait = 4;
		} else if (toolStage == 2) {
			ViewportTools.place(s.width * 0.4, s.height * 0.5, s.width, s.height, false);
			LOGGER.info("[tools] place -> groups={} selected={}", p.groups.size(), ViewportTools.selected == null ? null : ViewportTools.selected.name);
			if (ViewportTools.selected != null) LOGGER.info("[tools] npc root pos {}", java.util.Arrays.toString(java.util.Arrays.copyOf(ViewportTools.selected.find("Root").eval(0), 3)));
			shot(mc, "tools-1.png");
			toolStage = 3; toolWait = 6;
		} else if (toolStage == 3) {
			double[] tip = ViewportTools.gizmoTip(0, s.width, s.height);
			LOGGER.info("[tools] x-axis tip at {}", tip == null ? "null" : tip[0] + "," + tip[1]);
			if (tip != null) {
				boolean hit = ViewportTools.leftDown(tip[0], tip[1], s.width, s.height);
				ViewportTools.drag(tip[0] + 40, tip[1], false);
				ViewportTools.release();
				LOGGER.info("[tools] grabbed gizmo={} root pos after drag {}", hit, java.util.Arrays.toString(java.util.Arrays.copyOf(ViewportTools.selected.find("Root").eval(0), 3)));
			}
			shot(mc, "tools-2.png");
			toolStage = 4; toolWait = 8;
		} else if (toolStage == 4) {
			LOGGER.info("[tools] done");
			mc.setScreenAndShow(null);
			toolStage = -1;
			mc.stop();
		}
	}

	/** Builds "Steve runs then punches, camera orbits him, white sky, black ground" in code and exports it. */
	private static void sceneTest(Minecraft mc) {
		if (sceneStage < 0) return;
		Project p = EditorScreen.PROJECT;
		if (sceneStage == 0) {
			mc.setScreenAndShow(new EditorScreen());
			sceneStage = 1;
			return;
		}
		if (sceneStage == 1) {
			Vec3 pp = mc.player.position();
			p.groups.clear();
			Project.Group cam = p.group("Camera", "camera");
			Project.Group world = p.group("World", "world");
			Project.Group steve = EditorScreen.spawnNpc(p, "Steve", false, pp.x, pp.y, pp.z + 6, 180f);
			double startZ = pp.z + 6, endZ = pp.z;
			world.track("Sky color", 3).set(0, new float[]{1, 1, 1}, Ease.LINEAR);
			world.track("Ground color", 3).set(0, new float[]{0, 0, 0}, Ease.LINEAR);
			world.track("Time of day", 1).set(0, new float[]{6000}, Ease.LINEAR);
			var root = steve.track("Root", 10);
			root.keys.clear();
			float[] r0 = khoa.animator.client.npc.NpcManager.DEFAULT.clone();
			r0[0] = (float) pp.x; r0[1] = (float) pp.y; r0[2] = (float) startZ; r0[4] = 180f;
			float[] r1 = r0.clone(); r1[2] = (float) endZ;
			root.set(0, r0, Ease.LINEAR);
			root.set(60, r1, Ease.LINEAR);
			root.set(100, r1, Ease.LINEAR);
			khoa.animator.client.npc.Presets.add(steve, "Walking", 0, 3);
			for (int i = 0; i < 5; i++) khoa.animator.client.npc.Presets.add(steve, "Attacking", 60 + i * 8, 1);
			var pos = cam.track("Position", 3);
			var rot = cam.track("Rotation", 2);
			var fov = cam.track("FOV", 1);
			for (int k = 0; k <= 10; k++) {
				double t = k * 10;
				double cz = startZ + (endZ - startZ) * Math.min(1, t / 60.0);
				double th = Math.toRadians(k * 36);
				double cx = pp.x + 3.6 * Math.sin(th), cyaw = cz + 3.6 * Math.cos(th), cy = pp.y + 2.2;
				double dx = pp.x - cx, dy = (pp.y + 1.0) - cy, dz = cz - cyaw;
				float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
				float pitch = (float) Math.toDegrees(Math.atan2(-dy, Math.hypot(dx, dz)));
				pos.set(t, new float[]{(float) cx, (float) cy, (float) cyaw}, Ease.LINEAR);
				rot.set(t, new float[]{yaw, pitch}, Ease.LINEAR);
				fov.set(t, new float[]{60f}, Ease.LINEAR);
			}
			p.length = 100;
			LOGGER.info("[scene] built: groups={} steveKeys={}", p.groups.size(), steve.tracks.size());
			sceneStage = 2;
			return;
		}
		if (sceneStage == 2) {
			ExportManager.start(mc, p, 0, 100);
			sceneStage = 3;
			return;
		}
		if (sceneStage == 3) {
			if (ExportManager.running()) return;
			String st = ExportManager.status();
			if (!st.startsWith("Saved") && !st.contains("ffmpeg")) return;
			LOGGER.info("[scene] export: {}", st);
			sceneStage = -1;
			mc.stop();
		}
	}

	@Override
	public void onInitializeClient() {
		Animator.onWandUse = () -> openNext = true;
		ClientCommandRegistrationCallback.EVENT.register((d, ctx) ->
			d.register(ClientCommands.literal("animator").executes(c -> { openNext = true; return 1; })
				.then(ClientCommands.literal("selftest").executes(c -> { testStage = 0; return 1; }))));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (openNext) { openNext = false; mc.setScreenAndShow(new EditorScreen()); }
			if (!autoDone && System.getProperty("khoa.animator.autotest") != null && mc.player != null && ++bootTicks > 100) {
				autoDone = true;
				testStage = 0;
			}
			if (!autoDone && System.getProperty("khoa.animator.tools") != null && mc.player != null && ++bootTicks > 100) { autoDone = true; toolStage = 0; }
			if (!autoDone && System.getProperty("khoa.animator.scene") != null && mc.player != null && ++bootTicks > 100) { autoDone = true; sceneStage = 0; }
			ExportManager.tick(mc);
			selfTest(mc);
			sceneTest(mc);
			toolTest(mc);
		});
	}

	private static void shot(Minecraft mc, String name) {
		Path out = mc.gameDirectory.toPath().resolve(name);
		Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), img -> {
			try { img.writeToFile(out); LOGGER.info("[selftest] screenshot {}", out); }
			catch (Exception ex) { LOGGER.error("[selftest] screenshot failed", ex); }
		});
	}

	/** Opens the editor in the loaded world, builds a small scene in code, checks results and saves screenshots. */
	private static void selfTest(Minecraft mc) {
		if (testStage < 0) return;
		if (testStage == 0) {
			mc.setScreenAndShow(new EditorScreen());
			testStage = 1;
			return;
		}
		EditorScreen s = EditorScreen.active;
		if (s == null && testStage < 4) { testStage = -1; return; }
		Project p = EditorScreen.PROJECT;
		if (testStage == 1) {
			Vec3 pp = mc.player.position();
			p.groups.clear();
			p.group("Camera", "camera");
			p.group("World", "world");
			Project.Group npc = EditorScreen.spawnNpc(p, "Steve", false, pp.x, pp.y, pp.z + 3, 180f);
			npc.expanded = true;
			var head = npc.track("Head", 10);
			float[] a = khoa.animator.client.npc.NpcManager.DEFAULT.clone();
			float[] b = a.clone();
			b[4] = 40f;
			head.set(0, a, Ease.QUAD_IN_OUT);
			head.set(60, b, Ease.LINEAR);
			var arm = npc.track("Arm R", 10);
			float[] c = a.clone();
			c[3] = -80f;
			arm.set(0, a, Ease.LINEAR);
			arm.set(60, c, Ease.LINEAR);
			p.playhead = 60;
			EditorCam.pos = new Vec3(pp.x + 0.4, pp.y + 2.4, pp.z);
			EditorCam.yaw = 26f;
			EditorCam.pitch = 38f;
			LOGGER.info("[selftest] head yaw at t=30 -> {} (expect 20)", head.eval(30)[4]);
			EditorScreen.setTab(2);
			testStage = 10;
			shotDelay = 3;
			return;
		}
		if (testStage == 10 && --shotDelay <= 0) {
			boolean ok = s.side.clickLabel("Spawn Alex");
			LOGGER.info("[selftest] click Spawn Alex -> {}, groups={}", ok, p.groups.size());
			EditorScreen.setTab(1);
			testStage = 11;
			shotDelay = 3;
			return;
		}
		if (testStage == 11 && --shotDelay <= 0) {
			boolean ok = s.side.clickLabel("TP cam here");
			var pos = p.group("Camera", "camera").find("Position");
			var rot = p.group("Camera", "camera").find("Rotation");
			LOGGER.info("[selftest] TP cam here -> {} keys={} pos={} rot(yaw,pitch)={},{}", ok, pos == null ? 0 : pos.keys.size(),
				pos == null ? "-" : java.util.Arrays.toString(pos.keys.get(0).v), rot.keys.get(0).v[0], rot.keys.get(0).v[1]);
			EditorScreen.setTab(0);
			testStage = 12;
			shotDelay = 3;
			return;
		}
		if (testStage == 12 && --shotDelay <= 0) {
			boolean ok = s.side.clickLabel("");
			var t = p.group("World", "world").find("Time of day");
			t.keys.get(0).v[0] = 18000f;
			LOGGER.info("[selftest] World override -> {} keys={}", ok, t.keys.size());
			EditorScreen.setTab(2);
			// presets: pick "Walking" and "Die" and bake them
			var steve = p.group("Steve", "npc");
			p.playhead = 0;
			khoa.animator.client.npc.Presets.add(steve, "Walking", 0, 2);
			khoa.animator.client.npc.Presets.add(steve, "Die", 60, 1);
			LOGGER.info("[selftest] presets baked: Leg R keys={}, Root keys={}, Hurt keys={}, length={}", steve.find("Leg R").keys.size(), steve.find("Root").keys.size(), steve.find("Hurt").keys.size(), p.length);
			float[] mid = steve.find("Leg R").eval(5);
			LOGGER.info("[selftest] walk leg xRot at t=5 -> {} (expect 35)", mid[3]);
			var et = steve.track("Equip Head", 1);
			et.set(0, new float[]{5}, Ease.INSTANT);
			et.set(30, new float[]{0}, Ease.INSTANT);
			var ec = steve.track("Equip Main hand", 1);
			ec.set(0, new float[]{5}, Ease.INSTANT);
			LOGGER.info("[selftest] equip head t=10 -> {} ({})", et.eval(10)[0], khoa.animator.client.npc.Equipment.name(0, 5));
			p.playhead = 5;
			testStage = 2;
			shotDelay = 25;
			return;
		}
		if (testStage == 2 && --shotDelay <= 0) {
			shot(mc, "animator-selftest.png");
			// undo/redo + save/load round trip
			var h = EditorScreen.HISTORY;
			s.commit();
			int groupsBefore = p.groups.size();
			p.group("Temp", "npc");
			s.commit();
			s.undo();
			LOGGER.info("[selftest] undo: groups {} -> {} (expect equal), redo -> {}", groupsBefore, p.groups.size(), redoGroups(s, p));
			try {
				var f = EditorScreen.projectDir().resolve("selftest.json");
				khoa.animator.client.core.ProjectIO.save(p, f);
				int n = p.groups.size();
				p.groups.clear();
				khoa.animator.client.core.ProjectIO.load(p, f);
				LOGGER.info("[selftest] save/load: groups {} -> {} (expect equal), file {}", n, p.groups.size(), f);
			} catch (Exception ex) { LOGGER.error("[selftest] save/load failed", ex); }
			testStage = 3;
			shotDelay = 20;
			return;
		}
		if (testStage == 3 && --shotDelay <= 0) {
			testStage = 4;
			ExportManager.start(mc, p, 0, 40);
			return;
		}
		if (testStage == 4) {
			if (ExportManager.running() || !ExportManager.status().startsWith("Saved") && !ExportManager.status().contains("ffmpeg") && !ExportManager.status().startsWith("No ffmpeg")) return;
			LOGGER.info("[selftest] export: {}", ExportManager.status());
			LOGGER.info("[selftest] done");
			mc.setScreenAndShow(null);
			testStage = -1;
			if (System.getProperty("khoa.animator.autotest") != null) mc.stop();
		}
	}

	private static int redoGroups(EditorScreen s, Project p) {
		s.redo();
		int n = p.groups.size();
		s.undo();
		return n;
	}
}
