package khoa.animator.client;

import khoa.animator.client.core.Ease;
import khoa.animator.client.core.Project;
import khoa.animator.client.core.Track;
import khoa.animator.client.npc.NpcManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Right-hand panel: contents of the active tab. Buttons are re-registered every frame (immediate mode). */
public class SidePanel {
	private record Btn(int x, int y, int w, int h, String label, Runnable action) {}

	private final List<Btn> btns = new ArrayList<>();
	private final EditorScreen screen;
	private int cx, cy, cw;
	private Font font;
	private GuiGraphicsExtractor g;
	/** Shift held during the current click: steps are 5x bigger. */
	private boolean bigStep;
	public static boolean viewThroughCamera;
	private int npcCounter = 1;
	public int scroll;
	private int presetIdx;
	private int presetTimes = 1;

	public SidePanel(EditorScreen screen) { this.screen = screen; }

	public boolean click(double mx, double my, boolean shift) {
		bigStep = shift;
		for (Btn b : btns) {
			if (mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h) { b.action.run(); return true; }
		}
		return false;
	}

	/** Test hook: presses the first button with this label (as registered in the last frame). */
	public boolean clickLabel(String label) {
		for (Btn b : btns) if (b.label.equals(label)) { b.action.run(); return true; }
		return false;
	}

	private void button(int x, int y, int w, String label, boolean on, Runnable r) {
		int h = 12;
		g.fill(x, y, x + w, y + h, on ? 0xFF3A6FD8 : 0xFF2F3541);
		g.text(font, label, x + 3, y + 2, 0xFFFFFFFF);
		btns.add(new Btn(x, y, w, h, label, r));
	}

	/** "label  [-] value [+]" for components off..off+n of a track; every change keys the playhead. */
	private void valueRow(String label, Track t, int off, int n, float step, String[] names) {
		Project p = EditorScreen.PROJECT;
		float[] cur = t.eval(p.playhead);
		if (cur == null) cur = new float[t.dims];
		g.text(font, label, cx, cy + 2, 0xFF8892A0);
		int x = cx + 34;
		int cell = Math.max(52, (cw - 34) / n);
		for (int i = 0; i < n; i++) {
			final int idx = off + i;
			float v = cur[idx];
			button(x, cy, 10, "-", false, () -> nudge(t, idx, -step));
			g.text(font, String.format("%.2f", v), x + 12, cy + 2, 0xFFFFFFFF);
			button(x + 12 + 30, cy, 10, "+", false, () -> nudge(t, idx, step));
			x += cell;
		}
		cy += 14;
	}

	private void nudge(Track t, int idx, float delta) {
		Project p = EditorScreen.PROJECT;
		float[] v = t.eval(p.playhead);
		if (v == null) v = new float[t.dims];
		v[idx] += delta * (bigStep ? 5 : 1);
		Track.Key existing = t.keyAt(p.playhead);
		t.set(p.playhead, v, existing != null ? existing.ease : Ease.LINEAR);
	}

	public void render(GuiGraphicsExtractor g, Font font, int tab, int x, int y, int w) {
		this.g = g;
		this.font = font;
		btns.clear();
		cx = x + 6;
		cy = y + 4 - scroll;
		cw = w - 12;
		switch (tab) {
			case 0 -> worldTab();
			case 1 -> cameraTab();
			case 2 -> npcTab();
			case 5 -> projectTab();
			default -> g.text(font, "Coming soon", cx, cy, 0xFF8892A0);
		}
	}

	// ------------------------------------------------------------------ Project

	private String status = "";

	private void projectTab() {
		Project p = EditorScreen.PROJECT;
		g.text(font, "Project: " + p.name, cx, cy, 0xFFFFFFFF);
		cy += 14;
		button(cx, cy, 40, "Save", false, () -> {
			try {
				khoa.animator.client.core.ProjectIO.save(p, EditorScreen.projectDir().resolve(p.name + ".json"));
				status = "Saved " + p.name + ".json";
			} catch (Exception ex) { status = "Save failed: " + ex.getMessage(); }
		});
		button(cx + 44, cy, 40, "Load", false, () -> {
			try {
				khoa.animator.client.core.ProjectIO.load(p, EditorScreen.projectDir().resolve(p.name + ".json"));
				screen.timeline.selected.clear();
				screen.timeline.selectedTrack = null;
				status = "Loaded " + p.name + ".json";
			} catch (Exception ex) { status = "Load failed: " + ex.getMessage(); }
		});
		button(cx + 88, cy, 32, "New", false, () -> {
			p.groups.clear();
			p.group("Camera", "camera");
			p.group("World", "world");
			p.playhead = 0;
			screen.timeline.selected.clear();
			screen.timeline.selectedTrack = null;
			status = "New project";
		});
		cy += 16;
		button(cx, cy, 40, "Undo", false, screen::undo);
		button(cx + 44, cy, 40, "Redo", false, screen::redo);
		button(cx + 88, cy, 50, "Render", false, () -> ExportManager.start(Minecraft.getInstance(), p, 0, p.length));
		cy += 16;
		g.text(font, ExportManager.status(), cx, cy, 0xFF7FD1A0);
		cy += 12;
		g.text(font, status, cx, cy, 0xFF8892A0);
		cy += 12;
		g.text(font, "History: " + EditorScreen.HISTORY.size() + " states", cx, cy, 0xFF6B7482);
	}

	// ------------------------------------------------------------------ NPC

	private Project.Group ownerOf(Track t) {
		for (Project.Group gr : EditorScreen.PROJECT.groups) if (gr.tracks.contains(t)) return gr;
		return null;
	}

	private void npcTab() {
		Project p = EditorScreen.PROJECT;
		button(cx, cy, 70, "Spawn Steve", false, () -> spawn(false));
		button(cx + 74, cy, 70, "Spawn Alex", false, () -> spawn(true));
		cy += 16;
		Track t = screen.timeline.selectedTrack;
		Project.Group owner = t == null ? null : ownerOf(t);
		// preset picker: chosen here, only written to the timeline by "Add to NPC"
		String pn = khoa.animator.client.npc.Presets.NAMES[presetIdx];
		button(cx, cy, 10, "<", false, () -> presetIdx = (presetIdx + 7) % 8);
		g.text(font, pn, cx + 14, cy + 2, 0xFFFFFFFF);
		button(cx + 84, cy, 10, ">", false, () -> presetIdx = (presetIdx + 1) % 8);
		button(cx + 98, cy, 62, "Add to NPC", false, () -> addPreset(owner));
		cy += 14;
		if (khoa.animator.client.npc.Presets.repeatable(pn)) {
			button(cx, cy, 10, "-", false, () -> presetTimes = Math.max(1, presetTimes - 1));
			g.text(font, "x" + presetTimes + " cycles", cx + 14, cy + 2, 0xFF8892A0);
			button(cx + 70, cy, 10, "+", false, () -> presetTimes++);
			cy += 14;
		}
		Project.Group eqOwner = owner != null && owner.isNpc() ? owner : firstNpc();
		if (eqOwner != null) {
			for (int slot = 0; slot < khoa.animator.client.npc.Equipment.SLOTS.length; slot++) {
				final int sl = slot;
				final Project.Group og = eqOwner;
				Track et = og.find("Equip " + khoa.animator.client.npc.Equipment.SLOTS[slot]);
				float[] ev = et == null ? null : et.eval(EditorScreen.PROJECT.playhead);
				int cur = ev == null ? 0 : Math.round(ev[0]);
				g.text(font, khoa.animator.client.npc.Equipment.SLOTS[slot], cx, cy + 2, 0xFF8892A0);
				button(cx + 52, cy, 112, khoa.animator.client.npc.Equipment.name(slot, cur), false, () -> cycleItem(og, sl));
				cy += 14;
			}
		}
		if (owner == null || !owner.isNpc()) {
			g.text(font, "Select a body part row", cx, cy + 2, 0xFF8892A0);
			return;
		}
		g.text(font, owner.name + " / " + t.name, cx, cy, 0xFFFFFFFF);
		cy += 12;
		valueRow("Pos", t, 0, 3, 0.25f, null);
		valueRow("Rot", t, 3, 3, 5f, null);
		valueRow("Scale", t, 6, 3, 0.1f, null);
		valueRow("Opac", t, 9, 1, 0.1f, null);
		if (owner.isNpc()) {
			final Project.Group og = owner;
			button(cx, cy + 2, 90, og.slim ? "Model: Alex" : "Model: Steve", false, () -> og.slim = !og.slim);
		}
	}

	private Project.Group firstNpc() {
		for (Project.Group gr : EditorScreen.PROJECT.groups) if (gr.isNpc()) return gr;
		return null;
	}

	/** Next item in the slot's list (Shift: previous). Writes a key on the slot track and a marker key on the body part row. */
	private void cycleItem(Project.Group og, int slot) {
		Project p = EditorScreen.PROJECT;
		String tn = "Equip " + khoa.animator.client.npc.Equipment.SLOTS[slot];
		Track et = og.track(tn, 1);
		float[] ev = et.eval(p.playhead);
		int cur = ev == null ? 0 : Math.round(ev[0]);
		int n = khoa.animator.client.npc.Equipment.count(slot);
		int next = (cur + (bigStep ? n - 1 : 1)) % n;
		et.set(p.playhead, new float[]{next}, Ease.INSTANT);
		og.expanded = true;
	}

	private void addPreset(Project.Group owner) {
		Project p = EditorScreen.PROJECT;
		Project.Group target = owner != null && owner.isNpc() ? owner : null;
		if (target == null) for (Project.Group gr : p.groups) if (gr.isNpc()) { target = gr; break; }
		if (target == null) return;
		String pn = khoa.animator.client.npc.Presets.NAMES[presetIdx];
		double end = khoa.animator.client.npc.Presets.add(target, pn, p.playhead, presetTimes);
		target.expanded = true;
		if (end > p.length) p.length = Math.ceil(end + 10);
	}

	private void spawn(boolean slim) {
		Minecraft mc = Minecraft.getInstance();
		double yr = Math.toRadians(EditorCam.yaw);
		var pos = EditorCam.pos;
		double px = pos.x - Math.sin(yr) * 3, pz = pos.z + Math.cos(yr) * 3;
		double py = mc.player != null ? mc.player.getY() : pos.y - 1.6;
		String name = (slim ? "Alex " : "Steve ") + (npcCounter++);
		float yaw = EditorCam.yaw + 180f;
		EditorScreen.spawnNpc(EditorScreen.PROJECT, name, slim, px, py, pz, yaw).expanded = true;
	}

	// ------------------------------------------------------------------ Camera

	private void cameraTab() {
		Project p = EditorScreen.PROJECT;
		Project.Group cam = p.group("Camera", "camera");
		button(cx, cy, 80, "TP cam here", false, this::tpCamHere);
		button(cx + 84, cy, 90, "View thru cam", viewThroughCamera, () -> viewThroughCamera = !viewThroughCamera);
		cy += 16;
		valueRow("Pos", cam.track("Position", 3), 0, 3, 0.5f, null);
		valueRow("Yaw/P", cam.track("Rotation", 2), 0, 2, 5f, null);
		valueRow("FOV", cam.track("FOV", 1), 0, 1, 5f, null);
	}

	/** Moves the camera object to the editor viewport position AND rotation (key at the playhead). */
	public void tpCamHere() {
		Project p = EditorScreen.PROJECT;
		Project.Group cam = p.group("Camera", "camera");
		cam.track("Position", 3).set(p.playhead, new float[]{(float) EditorCam.pos.x, (float) EditorCam.pos.y, (float) EditorCam.pos.z}, Ease.LINEAR);
		cam.track("Rotation", 2).set(p.playhead, new float[]{EditorCam.yaw, EditorCam.pitch}, Ease.LINEAR);
		Track fov = cam.track("FOV", 1);
		if (fov.keys.isEmpty()) fov.set(p.playhead, new float[]{70}, Ease.LINEAR);
		cam.expanded = true;
	}

	// ------------------------------------------------------------------ World

	private void worldTab() {
		Project p = EditorScreen.PROJECT;
		Project.Group w = p.group("World", "world");
		Track time = w.track("Time of day", 1);
		boolean on = !time.keys.isEmpty();
		button(cx, cy, 12, on ? "x" : "", on, () -> {
			if (time.keys.isEmpty()) {
				long now = WorldApply.currentTime();
				time.set(p.playhead, new float[]{now % 24000}, Ease.LINEAR);
			} else {
				time.keys.clear();
				WorldApply.release();
			}
		});
		g.text(font, "Override time of day", cx + 16, cy + 2, 0xFFFFFFFF);
		cy += 16;
		if (on) {
			valueRow("Time", time, 0, 1, 500f, null);
			g.text(font, "0=6:00 6000=noon 12000=18:00 18000=midnight", cx, cy, 0xFF6B7482);
		}
	}
}
