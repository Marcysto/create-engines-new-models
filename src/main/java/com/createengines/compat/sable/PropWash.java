package com.createengines.compat.sable;

/** The arithmetic of a propeller's wash as air for a radiator, apart from Sable's types so a test can reach it. */
public final class PropWash {

	/**
	 * Create Aeronautics' small propellers give an airflow of 0.1 a unit of RPM at its default config, which makes this the RPM of
	 * the fan that is as strong. The Propeller Bearing's own scale (0.05 times the root of its sails) lands on the same scale.
	 */
	public static final double RPM_PER_AIRFLOW = 10;

	/** The most a propeller counts for: no more than a fan Create can turn (the same as the top of its own scale, 256). */
	public static final double MAX_RPM = 256;

	/** The widest a wash is searched for beside the line of its propeller, in blocks (a bearing's sails can be wide; this bounds the radiator's search). */
	public static final int MAX_SPREAD = 6;

	private PropWash() {
	}

	/** The fan RPM that a Sable propeller airflow stands for; 0 for none or for a value that is not a number. */
	public static double rpm(double airflow) {
		double rpm = Math.abs(airflow) * RPM_PER_AIRFLOW;
		return Double.isNaN(rpm) ? 0 : Math.min(rpm, MAX_RPM);
	}

	/** Whether a wash from a disc of {@code radius} blocks about its axis reaches a block {@code a} and {@code b} blocks off that axis. */
	public static boolean reaches(int a, int b, double radius) {
		return !Double.isNaN(radius) && Math.hypot(a, b) <= radius;
	}
}
