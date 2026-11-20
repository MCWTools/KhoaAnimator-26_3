package khoa.animator.client;

import com.mojang.blaze3d.platform.InputConstants;
import khoa.animator.client.core.Ease;
import khoa.animator.client.core.Project;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Resizable editor shell: viewport (left), side panel (right), timeline (bottom). Dividers are draggable. */
public class EditorScreen extends Screen {
	private static final int BAR_H = 20, GRIP = 4, MIN_PANEL = 120, MIN_TL = 60;
	/** Panel sizes survive reopening the editor. */
	private static int sideW = 200, tlH = 130;
	private static final String[] TABS = {"World", "Camera", "NPC", "Particle", "Block", "Project"};
	private static int tab = 2;
	public static EditorScreen active;
	public static final Project PROJECT = demo();
	public static khoa.animator.client.core.History HISTORY;
	private static String lastAutosave = "";
	private static boolean loadedAutosave;
	public final TimelinePanel timeline = new TimelinePanel(PROJECT);
	public final SidePanel side = new SidePanel(this);
	private int drag = 0; // 0 none, 1 side divider, 2 timeline divider

	public EditorScreen() {
		super(Component.literal("Animator"));
		active = this;
		if (!loadedAutosave) {
			loadedAutosave = true;
			try {
				var f = projectDir().resolve("autosave.json");
				if (java.nio.file.Files.exists(f)) khoa.animator.client.core.ProjectIO.load(PROJECT, f);
			} catch (Exception ex) { AnimatorClient.LOGGER.error("Could not load autosave", ex); }
			HISTORY = new khoa.animator.client.core.History(PROJECT);
		}
	}

	public static java.nio.file.Path projectDir() {
		return net.minecraft.client.Minecraft.getInstance().gameDirectory.toPath().resolve("khoa-animator").resolve("projects");
	}

	public void commit() { HISTORY.commit(); }

	public void undo() { if (HISTORY.undo()) { timeline.selected.clear(); timeline.selectedTrack = null; } }

	public void redo() { if (HISTORY.redo()) { timeline.selected.clear(); timeline.selectedTrack = null; } }

	private void autosave() {
		try {
			String now = khoa.animator.client.core.ProjectIO.toJson(PROJECT, false);
			if (now.equals(lastAutosave)) return;
			khoa.animator.client.core.ProjectIO.save(PROJECT, projectDir().resolve("autosave.json"));
			lastAutosave = now;
		} catch (Exception ex) { AnimatorClient.LOGGER.error("Autosave failed", ex); }
	}

	private static Project demo() {
		Project p = new Project();
		p.group("Camera", "camera");
		p.group("World", "world");
		return p;
	}

	/** Adds an NPC group with all part tracks; Root gets the spawn position at tick 0. */
	public static Project.Group spawnNpc(Project p, String name, boolean slim, double x, double y, double z, float yaw) {
		Project.Group npc = p.group(name, "npc");
		npc.slim = slim;
		for (String part : khoa.animator.client.npc.NpcEntity.PARTS) npc.track(part, 10);
		float[] root = khoa.animator.client.npc.NpcManager.DEFAULT.clone();
		root[0] = (float) x; root[1] = (float) y; root[2] = (float) z; root[4] = yaw;
		npc.track("Root", 10).set(0, root, Ease.LINEAR);
		return npc;
	}

	@Override public void tick() { PROJECT.advance(1); khoa.animator.client.npc.NpcManager.update(minecraft, PROJECT); WorldApply.update(minecraft, PROJECT); if (minecraft.level != null && ++autoTick % 100 == 0) autosave(); }
	private int autoTick;

	private long lastNs = System.nanoTime();
	private boolean looking;
	private double rightMoved;
	private boolean rightDown;
	private double rightX, rightY;
	private boolean inViewport(double x, double y) { return x < sideX() - GRIP && y > BAR_H && y < tlY() - GRIP; }

	@Override public void init() { EditorCam.startFromPlayer(minecraft); }
	@Override public void onClose() { super.onClose(); }
	@Override public void removed() { if (active == this) active = null; autosave(); EditorCam.stop(); khoa.animator.client.npc.NpcManager.clear(); WorldApply.release(); }
	@Override public boolean isPauseScreen() { return false; }
	/** The viewport is the live world: no vanilla blur or dark menu background. */
	@Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) {}
	/** Editing must not be interrupted by other GUIs. */
	@Override public boolean canInterruptWithAnotherScreen() { return false; }

	public static void setTab(int t) { tab = t; }

	public int sideX() { return width - sideW; }
	public int tlY() { return height - tlH; }
	public int sideW() { return sideW; }
	public int tlH() { return tlH; }

	private void clamp() {
		sideW = Math.max(MIN_PANEL, Math.min(width / 2, sideW));
		tlH = Math.max(MIN_TL, Math.min(height - BAR_H - 80, tlH));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
		clamp();
		int sx = sideX(), ty = tlY();
		long now = System.nanoTime(); double dts = Math.min(0.1, (now - lastNs) / 1e9); lastNs = now;
		EditorCam.fly(dts, InputConstants.isKeyDown(InputConstants.KEY_LSHIFT));
		g.fill(0, 0, width, BAR_H, 0xC822262E);
		g.text(font, "Khoa Animator", 6, 6, 0xFFFFFFFF);
		g.text(font, String.format("t=%.0f/%.0f %s", PROJECT.playhead, PROJECT.length, PROJECT.playing ? "PLAY" : ""), width - 110, 6, 0xFFFFFFFF);
		// viewport area stays transparent: the real world is rendered behind it
		g.text(font, "Viewport " + sx + "x" + (ty - BAR_H), 8, BAR_H + 8, 0xFF8892A0);
		g.fill(sx, BAR_H, width, ty, 0xC81B1E25);
		int tw = sideW / TABS.length;
		for (int i = 0; i < TABS.length; i++) {
			int x = sx + i * tw;
			g.fill(x, BAR_H, x + tw - 1, BAR_H + 16, i == tab ? 0xFF3A6FD8 : 0xFF2A2F39);
			String label = TABS[i];
			int lw = font.width(label);
			while (lw > tw - 2 && label.length() > 1) { label = label.substring(0, label.length() - 1); lw = font.width(label); }
			g.text(font, label, x + Math.max(1, (tw - 1 - lw) / 2), BAR_H + 4, 0xFFFFFFFF);
		}

		g.enableScissor(sx, BAR_H + 18, width, ty - GRIP / 2);
		side.render(g, font, tab, sx, BAR_H + 20, sideW);
		g.disableScissor();
		applyCameraView();
		g.enableScissor(0, BAR_H, Math.max(1, sx - GRIP / 2), Math.max(BAR_H + 1, ty - GRIP / 2));
		ViewportTools.render(g, width, height, mx, my);
		g.disableScissor();
		timeline.layout(0, ty + GRIP / 2, width, tlH - GRIP / 2);
		timeline.render(g, font);
		g.fill(sx - GRIP / 2, BAR_H, sx + GRIP / 2, ty, drag == 1 ? 0xFF3A6FD8 : 0xFF2F3541);
		g.fill(0, ty - GRIP / 2, width, ty + GRIP / 2, drag == 2 ? 0xFF3A6FD8 : 0xFF2F3541);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		double x = e.x(), y = e.y();
		if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			if (Math.abs(x - sideX()) <= GRIP && y > BAR_H && y < tlY()) { drag = 1; return true; }
			if (Math.abs(y - tlY()) <= GRIP) { drag = 2; return true; }
			if (x >= sideX() && y >= BAR_H && y < BAR_H + 16) {
				int i = (int) ((x - sideX()) / (sideW / TABS.length));
				if (i >= 0 && i < TABS.length) tab = i;
				return true;
			}
		}
		if (x >= sideX() && y > BAR_H + 16 && y < tlY() && side.click(x, y, e.hasShiftDown())) { commit(); return true; }
		if (e.button() == InputConstants.MOUSE_BUTTON_LEFT && inViewport(x, y) && ViewportTools.leftDown(x, y, width, height)) return true;
		if (timeline.mouseClicked(x, y, e.button(), e.hasControlDown())) return true;
		if (e.button() == InputConstants.MOUSE_BUTTON_RIGHT && x < sideX() && y > BAR_H && y < tlY()) { looking = true; rightDown = true; rightMoved = 0; rightX = x; rightY = y; return true; }
		return super.mouseClicked(e, dbl);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (drag == 1) { sideW = width - (int) e.x(); clamp(); return true; }
		if (drag == 2) { tlH = height - (int) e.y(); clamp(); return true; }
		if (timeline.mouseDragged(e.x(), e.y())) return true;
		if (ViewportTools.dragging()) { ViewportTools.drag(e.x(), e.y(), e.hasShiftDown()); return true; }
		if (looking) { rightMoved += Math.abs(dx) + Math.abs(dy); EditorCam.look(dx, dy); return true; }
		return super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		drag = 0;
		timeline.mouseReleased();
		commit();
		boolean wasDragging = ViewportTools.dragging();
		ViewportTools.release();
		if (wasDragging) commit();
		if (looking && rightDown && rightMoved < 4 && inViewport(rightX, rightY)) {
			ViewportTools.place(rightX, rightY, width, height, e.hasShiftDown());
			commit();
		}
		looking = false;
		rightDown = false;
		return super.mouseReleased(e);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (mx >= sideX() && my < tlY()) { side.scroll = Math.max(0, side.scroll - (int) (sy * 14)); return true; }
		return super.mouseScrolled(mx, my, sx, sy);
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		int k = e.key();
		if (k == InputConstants.KEY_ESCAPE) { onClose(); return true; }
		if (k == InputConstants.KEY_SPACE) {
			if (PROJECT.playhead >= PROJECT.length) PROJECT.playhead = 0;
			PROJECT.playing = !PROJECT.playing;
			return true;
		}
		if (e.hasControlDown() && k == InputConstants.KEY_Z) { undo(); return true; }
		if (e.hasControlDown() && k == InputConstants.KEY_Y) { redo(); return true; }
		if (k == InputConstants.KEY_DELETE) { timeline.deleteSelected(); commit(); return true; }
		if (k == InputConstants.KEY_K) { timeline.keyAtPlayhead(); commit(); return true; }
		return true; // swallow everything else so other mods' hotkeys stay quiet while editing
	}

	// --- hooks for the code-driven self test ---
	public void testDrag(int which, int pos) {
		if (which == 1) sideW = width - pos; else tlH = height - pos;
		clamp();
	}

	/** "View through camera": the viewport shows the scene camera as evaluated at the playhead. */
	private void applyCameraView() { applyCameraView(PROJECT, false); }

	public static void applyCameraView(Project PROJECT, boolean force) {
		var cam = PROJECT.group("Camera", "camera");
		var pos = cam.find("Position");
		var rot = cam.find("Rotation");
		var fov = cam.find("FOV");
		boolean on = (force || SidePanel.viewThroughCamera) && pos != null && !pos.keys.isEmpty();
		EditorCam.override = on;
		EditorCam.fov = 0;
		if (!on) return;
		float[] pv = pos.eval(PROJECT.playhead);
		EditorCam.oPos = new net.minecraft.world.phys.Vec3(pv[0], pv[1], pv[2]);
		float[] rv = rot == null ? null : rot.eval(PROJECT.playhead);
		EditorCam.oYaw = rv == null ? 0 : rv[0];
		EditorCam.oPitch = rv == null ? 0 : rv[1];
		float[] fv = fov == null ? null : fov.eval(PROJECT.playhead);
		EditorCam.fov = fv == null ? 0 : fv[0];
	}
}
