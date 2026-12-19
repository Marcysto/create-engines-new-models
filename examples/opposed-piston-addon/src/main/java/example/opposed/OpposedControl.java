package example.opposed;

/**
 * What the block entity tells the source: how far the injectors are open and how much diesel is in the tank (for the goggles). The tank
 * itself is a fluid tank the engine draws from through the feed it gives the source (API 1.5), so the source never touches it.
 * Plain Java: the block entity writes it on the server thread, the source reads it on the crank's steps.
 */
public final class OpposedControl {

	/** The most diesel a cylinder holds, mB. */
	public static final int CAPACITY = 1000;

	private volatile double throttle = 1;
	private volatile int stored;

	/** Share of a full shot the injectors give, 0 to 1. A redstone signal on the block closes it. */
	public double throttle() {
		return throttle;
	}

	public void setThrottle(double throttle) {
		this.throttle = Math.max(0, Math.min(1, throttle));
	}

	/** Diesel in the tank, mB, as of the last server tick. */
	public int stored() {
		return stored;
	}

	public void setStored(int mb) {
		stored = mb;
	}
}
