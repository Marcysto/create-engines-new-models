package com.createengines.content;

/**
 * Up to three numbers a goggle readout shows, as a client was last sent them, and how far each may move before that is worth
 * another packet. An engine tells its parts what they read every tick, so a reading has to be compared with the one last
 * sent: compared with last tick's, one that drifts slower than its step is never sent at all, however far it goes. Pure, so
 * it is unit tested.
 */
public final class SentReading {

	private final float stepA, stepB, stepC;
	private float a, b, c;

	public SentReading(float stepA, float stepB, float stepC) {
		this.stepA = stepA;
		this.stepB = stepB;
		this.stepC = stepC;
	}

	/** Whether any of these has moved its step or more from what the client has. */
	public boolean outOfDate(float a, float b, float c) {
		return Math.abs(a - this.a) >= stepA || Math.abs(b - this.b) >= stepB || Math.abs(c - this.c) >= stepC;
	}

	/** Takes these as what the client now has. */
	public void sent(float a, float b, float c) {
		this.a = a;
		this.b = b;
		this.c = c;
	}
}
