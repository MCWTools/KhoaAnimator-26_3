package khoa.animator.client;

import khoa.animator.client.core.Ease;
import khoa.animator.client.core.Project;
import khoa.animator.client.core.Track;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Mouse tools in the 3D viewport: right click a block = place an NPC there, left click an NPC = select it (outline),
 * drag a gizmo arrow = move the selected NPC along that axis (keys the Root position at the playhead).
 */
public final class ViewportTools {
	public static Project.Group selected;
	private static int axis = -1;      // axis being dragged: 0 x, 1 y, 2 z
	private static int hoverAxis = -1;
	private static double mx0, my0;
	private static float[] startVals;
	private static double sx, sy;      // screen vector of one world unit along the dragged axis
	private static final float ARM = 1.5f;
	private static final int[] AXIS_COLOR = {0xFFE5484D, 0xFF46C46B, 0xFF4C8DFF};
	private static final Vec3[] AXIS_DIR = {new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, 1)};

	private ViewportTools() {}

	// ---------------------------------------------------------------- camera math

	private record Cam(Vec3 pos, Vec3 f, Vec3 r, Vec3 u, double tan, double aspect, int w, int h) {
		/** Screen position of a world point, or null if it is behind the camera. */
		double[] project(Vec3 p) {
			Vec3 d = p.subtract(pos);
			double z = d.dot(f);
			if (z < 0.05) return null;
			double nx = d.dot(r) / (z * tan * aspect), ny = d.dot(u) / (z * tan);
			return new double[]{(nx + 1) * 0.5 * w, (1 - ny) * 0.5 * h};
		}

		Vec3 ray(double mx, double my) {
			double nx = mx / w * 2 - 1, ny = 1 - my / h * 2;
			return f.add(r.scale(nx * tan * aspect)).add(u.scale(ny * tan)).normalize();
		}
	}

	private static Cam cam(int w, int h) {
		Minecraft mc = Minecraft.getInstance();
		double yr = Math.toRadians(EditorCam.yaw()), pr = Math.toRadians(EditorCam.pitch());
		Vec3 f = new Vec3(-Math.sin(yr) * Math.cos(pr), -Math.sin(pr), Math.cos(yr) * Math.cos(pr));
		Vec3 r = new Vec3(-Math.cos(yr), 0, -Math.sin(yr));
		Vec3 u = r.cross(f);
		double fov = EditorCam.fov != 0 ? EditorCam.fov : mc.options.fov().get();
		return new Cam(EditorCam.pos(), f, r, u, Math.tan(Math.toRadians(fov) / 2), (double) w / h, w, h);
	}

	// ---------------------------------------------------------------- NPC geometry

	private static float[] root(Project.Group g) {
		Track t = g.find("Root");
		float[] v = t == null ? null : t.eval(EditorScreen.PROJECT.playhead);
		return v == null ? khoa.animator.client.npc.NpcManager.DEFAULT.clone() : v;
	}

	private static AABB box(Project.Group g) {
		float[] v = root(g);
		double sxs = Math.max(0.2, v[6]), sys = Math.max(0.2, v[7]), szs = Math.max(0.2, v[8]);
		return new AABB(v[0] - 0.35 * sxs, v[1], v[2] - 0.35 * szs, v[0] + 0.35 * sxs, v[1] + 1.85 * sys, v[2] + 0.35 * szs);
	}

	private static Vec3 origin(Project.Group g) {
		float[] v = root(g);
		return new Vec3(v[0], v[1] + 0.9 * Math.max(0.2, v[7]), v[2]);
	}

	private static Project.Group pickNpc(Vec3 from, Vec3 dir) {
		Project.Group best = null;
		double bestD = 200;
		for (Project.Group g : EditorScreen.PROJECT.groups) {
			if (!g.isNpc()) continue;
			Optional<Vec3> hit = box(g).inflate(0.05).clip(from, from.add(dir.scale(200)));
			if (hit.isPresent()) {
				double d = hit.get().distanceTo(from);
				if (d < bestD) { bestD = d; best = g; }
			}
		}
		return best;
	}

	// ---------------------------------------------------------------- actions

	/** Left button pressed in the viewport. @return true if the click was used. */
	public static boolean leftDown(double mx, double my, int w, int h) {
		Cam c = cam(w, h);
		if (selected != null && !EditorScreen.PROJECT.groups.contains(selected)) selected = null;
		if (selected != null) {
			int a = gizmoHit(c, mx, my);
			if (a >= 0) {
				axis = a;
				mx0 = mx; my0 = my;
				float[] r = root(selected);
				startVals = r.clone();
				Vec3 o = origin(selected);
				double[] p0 = c.project(o), p1 = c.project(o.add(AXIS_DIR[a]));
				sx = p1 == null || p0 == null ? 0 : p1[0] - p0[0];
				sy = p1 == null || p0 == null ? 0 : p1[1] - p0[1];
				return true;
			}
		}
		Project.Group hit = pickNpc(c.pos, c.ray(mx, my));
		select(hit);
		return hit != null;
	}

	public static void select(Project.Group g) {
		selected = g;
		axis = -1;
		if (g != null) {
			g.expanded = true;
			EditorScreen s = EditorScreen.active;
			if (s != null) {
				s.timeline.selectedTrack = g.find("Root");
				EditorScreen.setTab(2);
			}
		}
	}

	/** Test helper: screen position of the tip of a gizmo axis, or null. */
	public static double[] gizmoTip(int a, int w, int h) {
		if (selected == null) return null;
		return cam(w, h).project(origin(selected).add(AXIS_DIR[a].scale(ARM)));
	}

	public static boolean dragging() { return axis >= 0; }

	public static void drag(double mx, double my, boolean snap) {
		if (axis < 0 || selected == null) return;
		double len2 = sx * sx + sy * sy;
		if (len2 < 1e-6) return;
		double units = ((mx - mx0) * sx + (my - my0) * sy) / len2;
		float val = startVals[axis] + (float) units;
		if (snap) val = Math.round(val * 4f) / 4f;
		Track t = selected.track("Root", 10);
		float[] v = startVals.clone();
		v[axis] = val;
		Track.Key existing = t.keyAt(EditorScreen.PROJECT.playhead);
		t.set(EditorScreen.PROJECT.playhead, v, existing != null ? existing.ease : Ease.LINEAR);
	}

	public static void release() { axis = -1; }

	/** Right click on a block in the viewport: place a new NPC standing there, facing the camera. */
	public static void place(double mx, double my, int w, int h, boolean alex) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		Cam c = cam(w, h);
		Vec3 from = c.pos;
		Vec3 to = from.add(c.ray(mx, my).scale(120));
		BlockHitResult hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
		if (hit.getType() != HitResult.Type.BLOCK) return;
		Vec3 p = hit.getLocation();
		// standing on the surface that was clicked (side faces: next to the block, at its floor)
		double y = hit.getDirection() == net.minecraft.core.Direction.UP ? p.y : Math.floor(p.y);
		Vec3 spot = new Vec3(p.x + hit.getDirection().getStepX() * 0.35, y, p.z + hit.getDirection().getStepZ() * 0.35);
		String base = alex ? "Alex " : "Steve ";
		int n = 1;
		while (nameTaken(base + n)) n++;
		float yaw = (float) Math.toDegrees(Math.atan2(-(c.pos.x - spot.x), c.pos.z - spot.z)) ;
		Project.Group g = EditorScreen.spawnNpc(EditorScreen.PROJECT, base + n, alex, spot.x, spot.y, spot.z, yaw);
		select(g);
		EditorScreen.HISTORY.commit();
	}

	private static boolean nameTaken(String name) {
		for (Project.Group g : EditorScreen.PROJECT.groups) if (g.name.equals(name)) return true;
		return false;
	}

	// ---------------------------------------------------------------- drawing

	private static int gizmoHit(Cam c, double mx, double my) {
		Vec3 o = origin(selected);
		double[] p0 = c.project(o);
		if (p0 == null) return -1;
		int best = -1;
		double bestD = 9;
		for (int a = 0; a < 3; a++) {
			double[] p1 = c.project(o.add(AXIS_DIR[a].scale(ARM)));
			if (p1 == null) continue;
			double d = segDist(mx, my, p0[0], p0[1], p1[0], p1[1]);
			if (d < bestD) { bestD = d; best = a; }
		}
		return best;
	}

	private static double segDist(double px, double py, double ax, double ay, double bx, double by) {
		double dx = bx - ax, dy = by - ay, l2 = dx * dx + dy * dy;
		double t = l2 == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / l2));
		return Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
	}

	private static void line(GuiGraphicsExtractor g, double x0, double y0, double x1, double y1, int color, int th) {
		int steps = (int) Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
		if (steps > 4000) return;
		for (int i = 0; i <= steps; i++) {
			int x = (int) (x0 + (x1 - x0) * i / steps), y = (int) (y0 + (y1 - y0) * i / steps);
			g.fill(x - th / 2, y - th / 2, x - th / 2 + th, y - th / 2 + th, color);
		}
	}

	/** Draws the selection outline and the move gizmo. Call with the scissor set to the viewport. */
	public static void render(GuiGraphicsExtractor g, int w, int h, int mx, int my) {
		if (selected == null || !EditorScreen.PROJECT.groups.contains(selected)) { selected = null; return; }
		Cam c = cam(w, h);
		AABB b = box(selected);
		Vec3[] k = new Vec3[8];
		for (int i = 0; i < 8; i++) k[i] = new Vec3((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ);
		int[][] edges = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
		for (int[] e : edges) {
			double[] a = c.project(k[e[0]]), d = c.project(k[e[1]]);
			if (a != null && d != null) line(g, a[0], a[1], d[0], d[1], 0xFFFFE08A, 1);
		}
		Vec3 o = origin(selected);
		double[] p0 = c.project(o);
		if (p0 == null) return;
		hoverAxis = axis >= 0 ? axis : gizmoHit(c, mx, my);
		for (int a = 0; a < 3; a++) {
			double[] p1 = c.project(o.add(AXIS_DIR[a].scale(ARM)));
			if (p1 == null) continue;
			int col = AXIS_COLOR[a];
			boolean hot = a == hoverAxis;
			line(g, p0[0], p0[1], p1[0], p1[1], hot ? 0xFFFFFFFF : col, hot ? 3 : 2);
			int hs = hot ? 6 : 5;
			g.fill((int) p1[0] - hs, (int) p1[1] - hs, (int) p1[0] + hs, (int) p1[1] + hs, col);
			g.outline((int) p1[0] - hs, (int) p1[1] - hs, hs * 2, hs * 2, 0xFF000000);
		}
		g.fill((int) p0[0] - 2, (int) p0[1] - 2, (int) p0[0] + 3, (int) p0[1] + 3, 0xFFFFFFFF);
	}
}
