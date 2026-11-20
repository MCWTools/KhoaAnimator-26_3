package khoa.animator.client;

import com.mojang.blaze3d.platform.InputConstants;
import khoa.animator.client.core.Ease;
import khoa.animator.client.core.Project;
import khoa.animator.client.core.Track;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** Dope-sheet: collapsible group tree on the left, keys and playhead on the right. */
public class TimelinePanel {
	static final int LABEL_W = 110, ROW_H = 12, RULER_H = 12, INDENT = 10;

	private record Row(Project.Group group, Track track) {}

	public final Project project;
	public final Set<Track.Key> selected = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
	public Track selectedTrack;
	int x, y, w, h;
	private double pxPerTick = 4;
	private Track dragTrack;
	private Track.Key dragKey;
	private double dragGrabTick;
	private boolean seeking;

	public TimelinePanel(Project p) { this.project = p; }

	public void layout(int x, int y, int w, int h) { this.x = x; this.y = y; this.w = w; this.h = h; }

	private List<Row> rows() {
		List<Row> r = new ArrayList<>();
		for (Project.Group g : project.groups) {
			r.add(new Row(g, null));
			if (g.expanded) for (Track t : g.tracks) r.add(new Row(g, t));
		}
		return r;
	}

	private double tickAt(double mx) { return (mx - (x + LABEL_W)) / pxPerTick; }
	private int pxOf(double tick) { return (int) (x + LABEL_W + tick * pxPerTick); }

	public void render(GuiGraphicsExtractor g, Font font) {
		pxPerTick = Math.max(1, (w - LABEL_W - 10) / Math.max(20, project.length));
		g.fill(x, y, x + w, y + h, 0xCC181B21);
		g.fill(x, y, x + w, y + RULER_H, 0xFF22262E);
		int step = pxPerTick * 10 < 24 ? 50 : 10;
		for (int t = 0; t <= project.length; t += step) {
			int px = pxOf(t);
			g.fill(px, y + RULER_H - 4, px + 1, y + RULER_H, 0xFF6B7482);
			g.text(font, Integer.toString(t), px + 2, y + 2, 0xFF8892A0);
		}
		int ry = y + RULER_H;
		for (Row r : rows()) {
			if (ry + ROW_H > y + h) break;
			boolean grp = r.track == null;
			g.fill(x, ry, x + w, ry + ROW_H - 1, grp ? 0xDD222834 : (r.track == selectedTrack ? 0xDD2A3550 : 0xAA1C2028));
			int lx = x + 3 + (grp ? 0 : INDENT);
			String label = grp ? (r.group.expanded ? "^ " : "> ") + r.group.name : r.track.name;
			g.text(font, label, lx, ry + 2, grp ? 0xFFFFFFFF : 0xFFC8CFDA);
			if (grp) {
				for (Track t : r.group.tracks) for (Track.Key k : t.keys) drawKey(g, k, ry, 0xFF6B7482, false);
			} else {
				for (Track.Key k : r.track.keys) drawKey(g, k, ry, 0xFFE8B84A, selected.contains(k));
			}
			ry += ROW_H;
		}
		g.fill(x + LABEL_W - 1, y, x + LABEL_W, y + h, 0xFF2F3541);
		int ph = pxOf(project.playhead);
		g.fill(ph, y, ph + 1, y + h, 0xFFE5484D);
	}

	private void drawKey(GuiGraphicsExtractor g, Track.Key k, int ry, int color, boolean sel) {
		int px = pxOf(k.t), cy = ry + ROW_H / 2;
		g.fill(px - 3, cy - 3, px + 3, cy + 3, sel ? 0xFFFFFFFF : 0xFF000000);
		g.fill(px - 2, cy - 2, px + 2, cy + 2, color);
	}

	private Row rowAt(double my) {
		int i = (int) ((my - y - RULER_H) / ROW_H);
		List<Row> r = rows();
		return my >= y + RULER_H && i >= 0 && i < r.size() ? r.get(i) : null;
	}

	private Track.Key keyNear(Track t, double mx) {
		for (Track.Key k : t.keys) if (Math.abs(pxOf(k.t) - mx) <= 4) return k;
		return null;
	}

	public boolean inside(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	public boolean mouseClicked(double mx, double my, int button, boolean ctrl) {
		if (!inside(mx, my)) return false;
		if (my < y + RULER_H) {
			if (button == InputConstants.MOUSE_BUTTON_LEFT) { seeking = true; seek(mx); }
			return true;
		}
		Row r = rowAt(my);
		if (r == null) {
			if (button == InputConstants.MOUSE_BUTTON_LEFT && mx >= x + LABEL_W) { seeking = true; seek(mx); }
			return true;
		}
		if (mx < x + LABEL_W) {
			if (r.track == null) r.group.expanded = !r.group.expanded;
			else selectedTrack = r.track;
			return true;
		}
		Track t = r.track;
		if (t == null) { seeking = true; seek(mx); return true; }
		selectedTrack = t;
		Track.Key k = keyNear(t, mx);
		if (k == null) { if (!ctrl) selected.clear(); seeking = true; seek(mx); return true; }
		if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
			Ease[] all = Ease.values();
			k.ease = all[(k.ease.ordinal() + 1) % all.length]; // placeholder for the ease menu
			return true;
		}
		if (ctrl) { if (!selected.remove(k)) selected.add(k); }
		else if (!selected.contains(k)) { selected.clear(); selected.add(k); }
		dragTrack = t; dragKey = k; dragGrabTick = tickAt(mx) - k.t;
		return true;
	}

	private void seek(double mx) {
		project.playhead = Math.max(0, Math.min(project.length, Math.round(tickAt(mx))));
	}

	public boolean mouseDragged(double mx, double my) {
		if (seeking) { seek(mx); return true; }
		if (dragKey == null) return false;
		double target = Math.max(0, Math.round(tickAt(mx) - dragGrabTick));
		double delta = target - dragKey.t;
		if (delta != 0) {
			for (Track.Key k : selected) if (k.t + delta < 0) return true;
			for (Track.Key k : selected) k.t += delta;
			dragTrack.sort();
		}
		return true;
	}

	public void mouseReleased() { seeking = false; dragKey = null; dragTrack = null; }

	public void deleteSelected() {
		for (Project.Group g : project.groups) for (Track t : g.tracks) t.keys.removeIf(selected::contains);
		selected.clear();
	}

	/** Adds a key at the playhead on the selected track, using its current value (or zeros). */
	public void keyAtPlayhead() {
		if (selectedTrack == null || selectedTrack.locked) return;
		float[] v = selectedTrack.eval(project.playhead);
		selectedTrack.set(project.playhead, v == null ? new float[selectedTrack.dims] : v, Ease.LINEAR);
	}
}
