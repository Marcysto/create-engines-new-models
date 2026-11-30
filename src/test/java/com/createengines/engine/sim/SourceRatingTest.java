package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;

/** What the dynamometer does with sources a pack or an addon added (API 1.4): only those that offer a rating copy count. */
class SourceRatingTest {

	private static final double TORQUE = 0.5;

	/** A steady torque, which offers {@link #copy} to the dynamometer. */
	private static class Motor extends AbstractTorqueSource {
		TorqueSource copy;
		int steps;

		@Override
		public double advance(double angle, double rotaryAngle, int direction, double delta, double dt) {
			steps++;
			return TORQUE * Math.toRadians(delta);
		}

		@Override
		public double availableWork() {
			return TORQUE * Math.toRadians(720);
		}

		@Override
		public TorqueSource ratingCopy() {
			return copy;
		}
	}

	private static EngineSimulation engine(TorqueSource source) {
		EngineSimulation engine = new EngineSimulation(List.of(), 1, 0.1);
		engine.addSource(source);
		return engine;
	}

	private static double peak(EngineSimulation engine) {
		return Dynamometer.peakTorque(Dynamometer.torqueCurve(engine), 128);
	}

	@Test
	void aSourceThatOffersNothingIsNotRated() {
		Motor live = new Motor();
		assertEquals(0, peak(engine(live)), 1e-9);
		assertEquals(0, live.steps);
		assertNull(new AbstractTorqueSource() {
			@Override
			public double advance(double angle, double rotaryAngle, int direction, double delta, double dt) {
				return 0;
			}

			@Override
			public double availableWork() {
				return 0;
			}
		}.ratingState());
	}

	@Test
	void theCopyIsWhatIsRatedAndTheLiveSourceIsNeverStepped() {
		List<Motor> copies = new ArrayList<>();
		Motor live = new Motor() {
			@Override
			public TorqueSource ratingCopy() {
				Motor copy = new Motor();
				copies.add(copy);
				return copy;
			}
		};
		assertEquals(TORQUE - 0.1, peak(engine(live)), 0.01);
		assertEquals(0, live.steps);
		assertTrue(copies.size() > 1, "a fresh copy for each speed");
		assertTrue(copies.stream()
			.allMatch(copy -> copy.steps > 0));
	}

	@Test
	void aSourceThatOffersItselfIsLeftOut() {
		Motor live = new Motor();
		live.copy = live;
		assertEquals(0, peak(engine(live)), 1e-9);
		assertEquals(0, live.steps);
	}

	@Test
	void aSourceThatFailsToOfferACopyIsLeftOutAndStopsNothing() {
		EngineSimulation engine = engine(new Motor() {
			@Override
			public TorqueSource ratingCopy() {
				throw new IllegalStateException("on purpose");
			}
		});
		Motor good = new Motor();
		good.copy = new Motor();
		engine.addSource(good);
		Logger log = Logger.getLogger(Dynamometer.class.getName());
		List<String> said = new ArrayList<>();
		Handler listen = new Handler() {
			@Override
			public void publish(LogRecord record) {
				said.add(record.getMessage());
			}

			@Override
			public void flush() {
			}

			@Override
			public void close() {
			}
		};
		log.addHandler(listen);
		log.setUseParentHandlers(false);
		try {
			assertEquals(TORQUE - 0.1, peak(engine), 0.01);
		} finally {
			log.removeHandler(listen);
			log.setUseParentHandlers(true);
		}
		assertTrue(said.stream()
			.anyMatch(line -> line.contains("ratingCopy failed")), "an addon author is told: " + said);
	}

	/** A breathing source that remembers what it was told. */
	private static class Lungs extends Motor implements Breather {
		double intake = 1;
		int wholeEngineAir;
		Lungs twin;

		@Override
		public TorqueSource ratingCopy() {
			return twin;
		}

		@Override
		public void setIntake(double pressure, double temperature) {
			wholeEngineAir++;
		}

		@Override
		public double intakePressure() {
			return intake;
		}

		@Override
		public void setIntakePressure(double pressure) {
			intake = pressure;
		}

		@Override
		public double intakeTemperature() {
			return 1;
		}

		@Override
		public void setIntakeTemperature(double temperature) {
		}

		@Override
		public double exhaustPressure() {
			return 1;
		}

		@Override
		public void setExhaustPressure(double pressure) {
		}
	}

	/** A breathing source attached to a port stays attached on the dynamometer, so blowers copied there can find it. */
	@Test
	void anAttachedSourcesCopyIsAttachedOnTheDynamometer() {
		Lungs live = new Lungs();
		live.twin = new Lungs();
		EngineSimulation engine = new EngineSimulation(List.of(), 1, 0.1);
		engine.addAttachedSource(live);
		Supercharger blower = new Supercharger(List.of(live));
		blower.driveRatio = 2;
		engine.addSupercharger(blower);
		assertSame(live, engine.sources()
			.get(0));
		assertEquals(TORQUE - 0.1, peak(engine), 0.05);
		assertTrue(live.twin.steps > 0, "the copy is on the dynamometer's crank");
		assertTrue(live.twin.intake > 1, "the copy breathes the copied blower: " + live.twin.intake);
		assertEquals(0, live.twin.wholeEngineAir, "an attached source breathes its network, not the engine's average");
		assertEquals(1, live.intake, 1e-9, "the live source is left alone");
	}

	/** One that breathes but was not attached to a port is not attached there either: it gets the engine's air as a whole. */
	@Test
	void anUnattachedBreathersCopyBreathesTheEnginesAirAsAWhole() {
		Lungs live = new Lungs();
		live.twin = new Lungs();
		peak(engine(live));
		assertTrue(live.twin.steps > 0);
		assertTrue(live.twin.wholeEngineAir > 0, "told the engine's air on the dynamometer");
		assertEquals(0, live.wholeEngineAir);
	}
}
