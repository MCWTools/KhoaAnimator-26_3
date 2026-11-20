package khoa.animator.client.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** One animated property: a sorted list of keys holding a float vector. Time is in ticks (20/s). */
public class Track {
	public static final class Key {
		public double t;
		public float[] v;
		public Ease ease = Ease.LINEAR;
		public Key(double t, float[] v, Ease e) { this.t = t; this.v = v.clone(); this.ease = e; }
	}

	public final String name;
	public final int dims;
	public final List<Key> keys = new ArrayList<>();
	public boolean muted, locked;

	public Track(String name, int dims) { this.name = name; this.dims = dims; }

	public Key keyAt(double t) {
		for (Key k : keys) if (Math.abs(k.t - t) < 1e-6) return k;
		return null;
	}

	/** Sets (or replaces) the key at tick t. */
	public Key set(double t, float[] v, Ease e) {
		Key k = keyAt(t);
		if (k == null) { k = new Key(t, v, e); keys.add(k); sort(); } else { k.v = v.clone(); k.ease = e; }
		return k;
	}

	public void sort() { keys.sort(Comparator.comparingDouble(k -> k.t)); }

	/** Value at tick t; null when the track has no keys. Works for any t without playing from 0. */
	public float[] eval(double t) {
		if (keys.isEmpty()) return null;
		Key first = keys.get(0);
		if (t <= first.t) return first.v.clone();
		Key last = keys.get(keys.size() - 1);
		if (t >= last.t) return last.v.clone();
		for (int i = 0; i < keys.size() - 1; i++) {
			Key a = keys.get(i), b = keys.get(i + 1);
			if (t >= a.t && t < b.t) {
				double p = a.ease.apply((t - a.t) / (b.t - a.t));
				float[] o = new float[dims];
				for (int d = 0; d < dims; d++) o[d] = (float) (a.v[d] + (b.v[d] - a.v[d]) * p);
				return o;
			}
		}
		return last.v.clone();
	}
}
