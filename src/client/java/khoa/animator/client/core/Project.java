package khoa.animator.client.core;

import java.util.ArrayList;
import java.util.List;

/** Everything saved in a project. Plain data: the evaluator and the UI both read this. */
public class Project {
	public static final int SCHEMA = 1;
	public String name = "Untitled";
	public double length = 200; // ticks
	public double playhead;
	public boolean playing;
	public final List<Group> groups = new ArrayList<>();

	/** A timeline group (an NPC, the camera, the world...) with its property tracks. */
	public static class Group {
		public final String name;
		public final String kind; // npc, camera, world
		public boolean slim;
		public final List<Track> tracks = new ArrayList<>();
		public boolean expanded;

		public Group(String name, String kind) { this.name = name; this.kind = kind; }

		public boolean isNpc() { return kind.equals("npc"); }

		public Track find(String n) {
			for (Track t : tracks) if (t.name.equals(n)) return t;
			return null;
		}

		public Track track(String n, int dims) {
			Track t = find(n);
			if (t == null) { t = new Track(n, dims); tracks.add(t); }
			return t;
		}
	}

	public Group group(String name, String kind) {
		for (Group g : groups) if (g.name.equals(name)) return g;
		Group g = new Group(name, kind);
		groups.add(g);
		return g;
	}

	/** Single global clock: advances every timeline together. */
	public void advance(double ticks) {
		if (!playing) return;
		playhead += ticks;
		if (playhead >= length) { playhead = length; playing = false; }
	}
}
