package khoa.animator.client.core;

/** Easing curves. The ease stored on a key shapes the segment from that key to the next. */
public enum Ease {
	INSTANT, LINEAR,
	QUAD_IN, QUAD_OUT, QUAD_IN_OUT,
	CUBIC_IN, CUBIC_OUT, CUBIC_IN_OUT,
	BOUNCE_IN, BOUNCE_OUT, BOUNCE_IN_OUT,
	OVERTHROW_IN, OVERTHROW_OUT, OVERTHROW_IN_OUT;

	private static double bounceOut(double t) {
		double n = 7.5625, d = 2.75;
		if (t < 1 / d) return n * t * t;
		if (t < 2 / d) { t -= 1.5 / d; return n * t * t + 0.75; }
		if (t < 2.5 / d) { t -= 2.25 / d; return n * t * t + 0.9375; }
		t -= 2.625 / d; return n * t * t + 0.984375;
	}

	private static double backIn(double t) { double c = 1.70158; return (c + 1) * t * t * t - c * t * t; }

	private static double inOut(double t, java.util.function.DoubleUnaryOperator in) {
		return t < 0.5 ? in.applyAsDouble(t * 2) / 2 : 1 - in.applyAsDouble((1 - t) * 2) / 2;
	}

	/** Maps linear progress 0..1 to eased progress. */
	public double apply(double t) {
		t = Math.max(0, Math.min(1, t));
		return switch (this) {
			case INSTANT -> t >= 1 ? 1 : 0;
			case LINEAR -> t;
			case QUAD_IN -> t * t;
			case QUAD_OUT -> 1 - (1 - t) * (1 - t);
			case QUAD_IN_OUT -> inOut(t, x -> x * x);
			case CUBIC_IN -> t * t * t;
			case CUBIC_OUT -> 1 - Math.pow(1 - t, 3);
			case CUBIC_IN_OUT -> inOut(t, x -> x * x * x);
			case BOUNCE_IN -> 1 - bounceOut(1 - t);
			case BOUNCE_OUT -> bounceOut(t);
			case BOUNCE_IN_OUT -> inOut(t, x -> 1 - bounceOut(1 - x));
			case OVERTHROW_IN -> backIn(t);
			case OVERTHROW_OUT -> 1 - backIn(1 - t);
			case OVERTHROW_IN_OUT -> inOut(t, Ease::backIn);
		};
	}
}
