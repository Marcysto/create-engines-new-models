package com.createengines.content;

/** What the synthesizer works out about one firing that needs none of its state. Pure Java, tested through the synthesizer. */
final class NoteFirings {

	private NoteFirings() {
	}

	/** Which of the grains' cylinder sizes is nearest. */
	static int sizeSet(float size) {
		return Math.round(size * (EngineGrains.SIZES - 1));
	}

	/** A little difference between cylinders, the same each time for the same one. */
	static float cylinderGain(int index) {
		int hash = index * 0x9E3779B1;
		hash ^= hash >>> 15;
		return 0.88f + 0.24f * ((hash & 0xFFFF) / 65535f);
	}

	/** The index of the first of the sorted {@code angles} the cycle at {@code phase} has yet to reach. */
	static int firstAfter(float[] angles, double phase) {
		int index = 0;
		while (index < angles.length && angles[index] <= phase)
			index++;
		return index;
	}

	/** A take other than {@code previous}, each of the others as likely, for {@code pick} from 0 to 1. */
	static int nextTake(int previous, float pick) {
		int step = Math.min(EngineGrains.TAKES - 2, (int) (pick * (EngineGrains.TAKES - 1)));
		return (previous + 1 + Math.max(0, step)) % EngineGrains.TAKES;
	}
}
