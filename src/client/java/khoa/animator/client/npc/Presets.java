package khoa.animator.client.npc;

import khoa.animator.client.core.Ease;
import khoa.animator.client.core.Project;
import khoa.animator.client.core.Track;

/** Animation presets, baked into ordinary keyframes at the playhead (nothing runs behind the timeline). */
public final class Presets {
	public static final String[] NAMES = {"Idle", "Walking", "Running", "Jumping", "Falling", "Attacking", "Took damage", "Die"};

	private Presets() {}

	/** Duration in ticks of one cycle (the "times" argument repeats cycles for looping presets). */
	public static double cycle(String name) {
		return switch (name) {
			case "Idle" -> 40;
			case "Walking" -> 20;
			case "Running" -> 10;
			case "Jumping" -> 14;
			case "Falling" -> 20;
			case "Attacking" -> 8;
			case "Took damage" -> 10;
			default -> 50; // Die
		};
	}

	public static boolean repeatable(String name) {
		return name.equals("Idle") || name.equals("Walking") || name.equals("Running");
	}

	private static float[] pose(float rx, float ry, float rz) {
		float[] v = NpcManager.DEFAULT.clone();
		v[3] = rx; v[4] = ry; v[5] = rz;
		return v;
	}

	private static void key(Project.Group g, String part, double t, float[] v, Ease e) {
		Track tr = g.track(part, 10);
		tr.set(t, v, e);
	}

	private static float[] rootAt(Project.Group g, double t) {
		Track root = g.track("Root", 10);
		float[] v = root.eval(t);
		return v == null ? NpcManager.DEFAULT.clone() : v;
	}

	/** Writes the preset for NPC group {@code g} starting at tick t0. Returns the end tick. */
	public static double add(Project.Group g, String name, double t0, int times) {
		int n = repeatable(name) ? Math.max(1, times) : 1;
		double c = cycle(name);
		float[] r0 = rootAt(g, t0);
		switch (name) {
			case "Idle" -> {
				for (int i = 0; i < n; i++) {
					double t = t0 + i * c;
					key(g, "Arm R", t, pose(0, 0, 2), Ease.QUAD_IN_OUT);
					key(g, "Arm L", t, pose(0, 0, -2), Ease.QUAD_IN_OUT);
					key(g, "Arm R", t + c / 2, pose(0, 0, 5), Ease.QUAD_IN_OUT);
					key(g, "Arm L", t + c / 2, pose(0, 0, -5), Ease.QUAD_IN_OUT);
					key(g, "Head", t, pose(0, 0, 0), Ease.QUAD_IN_OUT);
					key(g, "Head", t + c / 2, pose(2, 0, 0), Ease.QUAD_IN_OUT);
				}
				double e = t0 + n * c;
				key(g, "Arm R", e, pose(0, 0, 2), Ease.LINEAR);
				key(g, "Arm L", e, pose(0, 0, -2), Ease.LINEAR);
				key(g, "Head", e, pose(0, 0, 0), Ease.LINEAR);
			}
			case "Walking", "Running" -> {
				boolean run = name.equals("Running");
				float a = run ? 55 : 35;
				float lean = run ? 12 : 0;
				for (int i = 0; i < n; i++) {
					double t = t0 + i * c;
					for (int k = 0; k <= 4; k++) {
						float s = new float[]{0, 1, 0, -1, 0}[k];
						double tk = t + k * c / 4;
						key(g, "Arm R", tk, pose(-s * a, 0, 0), Ease.QUAD_IN_OUT);
						key(g, "Arm L", tk, pose(s * a, 0, 0), Ease.QUAD_IN_OUT);
						key(g, "Leg R", tk, pose(s * a, 0, 0), Ease.QUAD_IN_OUT);
						key(g, "Leg L", tk, pose(-s * a, 0, 0), Ease.QUAD_IN_OUT);
						key(g, "Body", tk, pose(lean, 0, 0), Ease.LINEAR);
					}
				}
				double e = t0 + n * c;
				for (String part : new String[]{"Arm R", "Arm L", "Leg R", "Leg L", "Body"}) key(g, part, e, pose(0, 0, 0), Ease.LINEAR);
			}
			case "Jumping" -> {
				key(g, "Root", t0, r0, Ease.QUAD_OUT);
				float[] up = r0.clone();
				up[1] += 1.0f;
				key(g, "Root", t0 + 7, up, Ease.QUAD_IN);
				key(g, "Root", t0 + c, r0, Ease.LINEAR);
				key(g, "Arm R", t0, pose(0, 0, 0), Ease.QUAD_OUT);
				key(g, "Arm L", t0, pose(0, 0, 0), Ease.QUAD_OUT);
				key(g, "Arm R", t0 + 7, pose(-160, 0, 10), Ease.QUAD_IN);
				key(g, "Arm L", t0 + 7, pose(-160, 0, -10), Ease.QUAD_IN);
				key(g, "Arm R", t0 + c, pose(0, 0, 0), Ease.LINEAR);
				key(g, "Arm L", t0 + c, pose(0, 0, 0), Ease.LINEAR);
				key(g, "Leg R", t0, pose(0, 0, 0), Ease.QUAD_OUT);
				key(g, "Leg L", t0, pose(0, 0, 0), Ease.QUAD_OUT);
				key(g, "Leg R", t0 + 7, pose(-25, 0, 0), Ease.QUAD_IN);
				key(g, "Leg L", t0 + 7, pose(15, 0, 0), Ease.QUAD_IN);
				key(g, "Leg R", t0 + c, pose(0, 0, 0), Ease.LINEAR);
				key(g, "Leg L", t0 + c, pose(0, 0, 0), Ease.LINEAR);
			}
			case "Falling" -> {
				key(g, "Arm R", t0, pose(0, 0, 0), Ease.QUAD_OUT);
				key(g, "Arm L", t0, pose(0, 0, 0), Ease.QUAD_OUT);
				key(g, "Arm R", t0 + 6, pose(-20, 0, 75), Ease.QUAD_IN_OUT);
				key(g, "Arm L", t0 + 6, pose(-20, 0, -75), Ease.QUAD_IN_OUT);
				key(g, "Arm R", t0 + 13, pose(-30, 0, 85), Ease.QUAD_IN_OUT);
				key(g, "Arm L", t0 + 13, pose(-30, 0, -85), Ease.QUAD_IN_OUT);
				key(g, "Arm R", t0 + c, pose(-20, 0, 75), Ease.LINEAR);
				key(g, "Arm L", t0 + c, pose(-20, 0, -75), Ease.LINEAR);
				key(g, "Leg R", t0, pose(0, 0, 0), Ease.QUAD_OUT);
				key(g, "Leg L", t0, pose(0, 0, 0), Ease.QUAD_OUT);
				key(g, "Leg R", t0 + 8, pose(10, 0, 8), Ease.LINEAR);
				key(g, "Leg L", t0 + 8, pose(-10, 0, -8), Ease.LINEAR);
				key(g, "Leg R", t0 + c, pose(10, 0, 8), Ease.LINEAR);
				key(g, "Leg L", t0 + c, pose(-10, 0, -8), Ease.LINEAR);
			}
			case "Attacking" -> {
				key(g, "Arm R", t0, pose(0, 0, 0), Ease.QUAD_OUT);
				key(g, "Arm R", t0 + 3, pose(-110, 0, 0), Ease.QUAD_IN);
				key(g, "Arm R", t0 + c, pose(0, 0, 0), Ease.LINEAR);
				key(g, "Body", t0, pose(0, 0, 0), Ease.QUAD_OUT);
				key(g, "Body", t0 + 3, pose(0, 18, 0), Ease.QUAD_IN);
				key(g, "Body", t0 + c, pose(0, 0, 0), Ease.LINEAR);
			}
			case "Took damage" -> {
				// red tint like vanilla's hurt overlay, plus a small flinch
				Track hurt = g.track("Hurt", 1);
				hurt.set(t0, new float[]{1}, Ease.INSTANT);
				hurt.set(t0 + c, new float[]{0}, Ease.INSTANT);
				float[] back = r0.clone();
				back[3] = -14;
				key(g, "Root", t0, r0, Ease.QUAD_OUT);
				key(g, "Root", t0 + 3, back, Ease.QUAD_IN);
				key(g, "Root", t0 + c, r0, Ease.LINEAR);
				key(g, "Head", t0, pose(0, 0, 0), Ease.QUAD_OUT);
				key(g, "Head", t0 + 3, pose(-20, 0, 0), Ease.QUAD_IN);
				key(g, "Head", t0 + c, pose(0, 0, 0), Ease.LINEAR);
			}
			default -> { // Die: red flash, fall over, stay, vanish (smoke is spawned by the NPC manager, not the particle timeline)
				Track hurt = g.track("Hurt", 1);
				hurt.set(t0, new float[]{1}, Ease.INSTANT);
				hurt.set(t0 + 12, new float[]{0}, Ease.INSTANT);
				float[] fallen = r0.clone();
				fallen[3] = -90;
				key(g, "Root", t0, r0, Ease.BOUNCE_OUT);
				key(g, "Root", t0 + 14, fallen, Ease.LINEAR);
				float[] gone = fallen.clone();
				gone[9] = 0;
				key(g, "Root", t0 + 38, fallen, Ease.INSTANT);
				key(g, "Root", t0 + 40, gone, Ease.LINEAR);
			}
		}
		return t0 + n * c;
	}
}
