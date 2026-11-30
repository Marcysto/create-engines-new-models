package example.opposed;

/**
 * What one Opposed Cylinder has to burn and how far its injectors are open. Plain Java: the block entity fills and saves it, and
 * the source draws from it on the crank's steps without ever touching the world.
 */
public final class OpposedFuel {

	/** The most diesel a cylinder holds, mB. */
	public static final int CAPACITY = 1000;

	private double amount;
	/** Share of a full shot the injectors give, 0 to 1. A redstone signal on the block closes it. */
	private double throttle = 1;
	private boolean changed;

	public double amount() {
		return amount;
	}

	public double throttle() {
		return throttle;
	}

	public void setThrottle(double throttle) {
		this.throttle = Math.clamp(throttle, 0, 1);
	}

	public void setAmount(double mb) {
		amount = Math.clamp(mb, 0, CAPACITY);
		changed = true;
	}

	/** Takes up to {@code mb} and says how much there was. */
	public double draw(double mb) {
		double taken = Math.min(mb, amount);
		if (taken > 0) {
			amount -= taken;
			changed = true;
		}
		return taken;
	}

	/** Whether the amount moved since this was last asked, so the block entity knows to save. */
	public boolean takeChanged() {
		boolean was = changed;
		changed = false;
		return was;
	}
}
