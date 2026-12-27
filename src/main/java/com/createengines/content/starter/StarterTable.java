package com.createengines.content.starter;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * What a real starter was measured to sound like, as {@code tools/starter_voice.py} writes it: how loud each of 40 bands is
 * through the first second as it takes hold and through one compression stroke, and the filters {@link StarterSynth} plays
 * those on its own gear teeth and noise with. No recording is in it. Read once, when the first starter is heard. Shared and
 * never changed. Pure Java.
 */
final class StarterTable {

	static final int BANDS = 40;
	private static final String PATH = "/assets/create_engines/starter_voice.bin";

	/** Seconds between rows, and a stroke's length. */
	final float rowSeconds, strokeSeconds;
	/** Teeth struck a second, the noise's share against them, what brings them to the noise's strength, their drag. */
	final float toothHz, toothShare, toothScale, bend;
	/** How much of the body is added back, for speakers that cannot carry the bass. */
	final float smallBoost;
	/** Filters as second-order sections of b0, b1, b2, a1, a2: each band's two, the tooth's blow, and the last two. */
	final double[][] bank = new double[BANDS][];
	final double[] toothCut, smallHigh, smallBody;
	/** For each row of a stroke, how far into the squeeze it is, 0 to 1. */
	final float[] load;
	/** For each band, its level row by row: taking hold, and through a stroke. */
	final float[][] onset, stroke;

	private static final class Holder {
		static final StarterTable TABLE = load();
	}

	static StarterTable get() {
		return Holder.TABLE;
	}

	private static StarterTable load() {
		InputStream found = StarterTable.class.getResourceAsStream(PATH);
		if (found == null)
			throw new IllegalStateException("Missing " + PATH);
		try (DataInputStream in = new DataInputStream(found)) {
			return new StarterTable(in);
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot read " + PATH, e);
		}
	}

	private StarterTable(DataInputStream in) throws IOException {
		byte[] magic = new byte[4];
		in.readFully(magic);
		int bands = in.readInt();
		int onsetRows = in.readInt();
		int strokeRows = in.readInt();
		if (!"CESV".equals(new String(magic, StandardCharsets.US_ASCII)) || bands != BANDS || onsetRows < 2 || onsetRows > 4000
			|| strokeRows < 2 || strokeRows > 400)
			throw new IOException("Not the starter's table: " + bands + " bands, " + onsetRows + " and " + strokeRows + " rows");
		rowSeconds = in.readFloat();
		strokeSeconds = in.readFloat();
		toothHz = in.readFloat();
		toothShare = in.readFloat();
		toothScale = in.readFloat();
		bend = in.readFloat();
		smallBoost = in.readFloat();
		for (int k = 0; k < BANDS; k++)
			bank[k] = doubles(in, 10);
		toothCut = doubles(in, 5);
		smallHigh = doubles(in, 5);
		smallBody = doubles(in, 10);
		load = floats(in, strokeRows);
		onset = new float[BANDS][];
		for (int k = 0; k < BANDS; k++)
			onset[k] = floats(in, onsetRows);
		stroke = new float[BANDS][];
		for (int k = 0; k < BANDS; k++)
			stroke[k] = floats(in, strokeRows);
	}

	private static double[] doubles(DataInputStream in, int count) throws IOException {
		double[] out = new double[count];
		for (int i = 0; i < count; i++)
			out[i] = in.readDouble();
		return out;
	}

	private static float[] floats(DataInputStream in, int count) throws IOException {
		float[] out = new float[count];
		for (int i = 0; i < count; i++)
			out[i] = in.readFloat();
		return out;
	}
}
