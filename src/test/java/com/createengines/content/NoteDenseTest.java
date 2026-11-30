package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Params;

/**
 * Many cylinders at high revs have to be louder and growl, not one airy tone no louder than a modest
 * engine, without breaking up into distortion, and no single harmonic of theirs may take over as a whistle (the author, 2026-11-28).
 * Pure synth, no Minecraft.
 */
class NoteDenseTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	private static final int WINDOW = 1 << 15;

	private static float[] render(int cylinders, float rpm) {
		float[] angles = new float[cylinders];
		for (int i = 0; i < cylinders; i++)
			angles[i] = i * 720f / cylinders;
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.set(new Params(rpm, angles, 1, 0.8f, 1));
		for (int i = 0; i < RATE; i++)
			synth.next();
		float[] out = new float[WINDOW];
		for (int i = 0; i < out.length; i++)
			out[i] = synth.next();
		return out;
	}

	private static double decibels(float[] samples) {
		double sum = 0;
		for (float sample : samples)
			sum += sample * sample;
		return 10 * Math.log10(sum / samples.length);
	}

	/** The power at each of the first half of the window's frequencies, windowed. */
	private static double[] spectrum(float[] samples) {
		int n = samples.length;
		double[] re = new double[n];
		double[] im = new double[n];
		for (int i = 0, j = 0; i < n; i++) {
			re[j] = samples[i] * (0.5 - 0.5 * Math.cos(2 * Math.PI * i / n));
			for (int bit = n >> 1; (j ^= bit) < bit && bit > 0; bit >>= 1);
		}
		for (int size = 2; size <= n; size <<= 1)
			for (int start = 0; start < n; start += size)
				for (int k = 0; k < size / 2; k++) {
					double turn = -2 * Math.PI * k / size;
					int a = start + k;
					int b = a + size / 2;
					double x = re[b] * Math.cos(turn) - im[b] * Math.sin(turn);
					double y = re[b] * Math.sin(turn) + im[b] * Math.cos(turn);
					re[b] = re[a] - x;
					im[b] = im[a] - y;
					re[a] += x;
					im[a] += y;
				}
		double[] power = new double[n / 2];
		for (int i = 0; i < power.length; i++)
			power[i] = re[i] * re[i] + im[i] * im[i];
		return power;
	}

	@Test
	void anEngineThatIsNotDenseIsLeftExactlyAsItWas() {
		NoteDense dense = new NoteDense();
		dense.follow(NoteDense.HUSH_FROM, 1);
		assertEquals(0, dense.hush());
		assertEquals(1, dense.flow());
		assertEquals(0, dense.share());
		assertEquals(1, dense.lift());
		assertEquals(1, dense.steady());
		assertEquals(1, NoteDense.roar(0));
		assertTrue(!dense.oneTake());
		for (int index = 0; index < 48; index++) {
			assertEquals(1, dense.strength(index));
			assertEquals(0, dense.late(index, 30));
		}
	}

	@Test
	void densityOnlyGrowsWithTheFiringRateAndStops() {
		float before = 0;
		for (float rate = 0; rate <= 600; rate++) {
			float share = NoteDense.share(rate);
			assertTrue(share >= before && share <= 1 && share - before < 0.02f, "at " + rate);
			before = share;
		}
		assertEquals(1, before);
	}

	@Test
	void theHissGoesBeforeTheRestBeginsAndStaysGone() {
		float before = 0;
		for (float rate = 0; rate <= 600; rate++) {
			float hush = NoteDense.hush(rate);
			assertTrue(hush >= before && hush <= 1 && hush >= NoteDense.share(rate), "at " + rate);
			before = hush;
		}
		assertEquals(1, NoteDense.hush(NoteDense.HUSH_BY));
		// A four at 2048 RPM, which the author heard as airy
		NoteDense four = new NoteDense();
		four.follow(4 * 2048 / 120f, 1);
		assertTrue(four.steady() < 0.35f && four.flow() < 0.4f && NoteDense.roar(four.hush()) < 0.35f,
			four.steady() + " " + four.flow() + " " + four.hush());
	}

	@Test
	void moreCylindersAtHighRevsAreLouder() {
		double four = decibels(render(4, 1024));
		double sixteen = decibels(render(16, 2048));
		double twentyFour = decibels(render(24, 2048));
		assertTrue(sixteen > four + 1.5, "a sixteen at 2048 against a four at 1024: " + sixteen + " against " + four);
		assertTrue(twentyFour > four + 1.5, "a twenty-four at 2048: " + twentyFour + " against " + four);
	}

	/** What repeats every cycle is a note; what does not is the hiss that made a dense engine airy. */
	@Test
	void aDenseEngineIsNotHiss() {
		for (int cylinders : new int[] {12, 24})
			for (float rpm : new float[] {1024, 1536, 2048}) {
				double[] power = spectrum(render(cylinders, rpm));
				double cycle = rpm / 120.0 * WINDOW / RATE;
				double whole = 0;
				double between = 0;
				for (int i = (int) (25.0 * WINDOW / RATE); i < power.length; i++) {
					whole += power[i];
					if (Math.abs(i / cycle - Math.round(i / cycle)) * cycle > 2)
						between += power[i];
				}
				assertTrue(between / whole < 0.2,
					cylinders + " cylinders at " + rpm + " RPM have this share between the cycle's tones: " + between / whole);
			}
	}

	@Test
	void theCylindersOfADenseEngineDifferAndTheSameWayEveryCycle() {
		NoteDense dense = new NoteDense();
		dense.follow(NoteDense.BY, 1);
		float weakest = 9;
		float strongest = 0;
		for (int index = 0; index < 24; index++) {
			weakest = Math.min(weakest, dense.strength(index));
			strongest = Math.max(strongest, dense.strength(index));
			assertEquals(dense.strength(index), dense.strength(index));
			double late = dense.late(index, 30);
			assertTrue(late >= 0 && late < 0.5 * 30, "late " + late);
		}
		assertTrue(weakest > 0.5f && strongest < 1.5f && strongest - weakest > 0.5f, weakest + " to " + strongest);
	}

	/** Every speed is tried before it fails, so one miss does not hide the rest. */
	@Test
	void noSingleHarmonicAboveTheFiringsWhistles() {
		List<String> whistling = new ArrayList<>();
		for (int cylinders : new int[] {8, 12, 16, 24})
			for (float rpm = 512; rpm <= 2048; rpm += 128) {
				double[] power = spectrum(render(cylinders, rpm));
				double firing = cylinders * rpm / 120.0;
				if (firing < NoteDense.BY / 2)
					continue;
				double whole = 0;
				for (int i = (int) (25.0 * WINDOW / RATE); i < power.length; i++)
					whole += power[i];
				double worst = 0;
				double at = 0;
				for (int i = (int) (Math.max(300, 1.5 * firing) * WINDOW / RATE); i < power.length - 3; i++) {
					double line = 0;
					for (int k = i - 3; k <= i + 3; k++)
						line += power[k];
					if (line / whole > worst) {
						worst = line / whole;
						at = i * (double) RATE / WINDOW;
					}
				}
				if (worst >= 0.2)
					whistling.add(String.format("%d cylinders at %.0f RPM: %.2f at %.0f Hz", cylinders, rpm, worst, at));
			}
		assertEquals(List.of(), whistling);
	}

	/**
	 * Staying under full scale is not enough: a note driven hard into its soft clip sounds broken long before. Measured as
	 * the share of samples past where the clip bends hardest, which the first try at this had at a quarter.
	 */
	@Test
	void aDenseEngineIsNotDrivenIntoDistortion() {
		for (int cylinders : new int[] {4, 8, 12, 16, 24})
			for (float rpm : new float[] {512, 1024, 2048}) {
				float[] samples = render(cylinders, rpm);
				int squashed = 0;
				for (float sample : samples)
					if (Math.abs(sample) > Math.tanh(1))
						squashed++;
				double share = squashed / (double) samples.length;
				assertTrue(share < 0.05, cylinders + " cylinders at " + rpm + " RPM are squashed this much: " + share);
			}
	}

	@Test
	void itNeverReachesFullScale() {
		for (float rpm : new float[] {512, 2048, 4096, 12000})
			for (float sample : render(24, rpm))
				assertTrue(Math.abs(sample) < 1, "full scale at " + rpm);
	}
}
