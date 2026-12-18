package com.createengines.compat.pym;

import com.createengines.content.EngineNoteSound;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.misterblusky9.pym.api.client.ScaledSound;

/**
 * Names Pym's {@link ScaledSound}, the interface Pym asks a sound for its own scale. An answer that is not a number means "no
 * scale", so Pym finds the sound's pitch ratio to be 1 and passes its stream through untouched. Apart from {@link PymCompat}
 * so that a change to Pym's classes can only take this with it. Reached only through {@link PymCompat}, on a client.
 */
final class PymBridge {

	private PymBridge() {
	}

	static EngineNoteSound note(CrankshaftBlockEntity crank) {
		return new UnscaledNote(crank);
	}

	static EngineNoteSound.Room room() {
		return new UnscaledRoom();
	}

	static final class UnscaledNote extends EngineNoteSound implements ScaledSound {

		UnscaledNote(CrankshaftBlockEntity crank) {
			super(crank);
		}

		@Override
		public double soundScale() {
			return PymScale.NONE;
		}
	}

	static final class UnscaledRoom extends EngineNoteSound.Room implements ScaledSound {

		UnscaledRoom() {
			super();
		}

		@Override
		public double soundScale() {
			return PymScale.NONE;
		}
	}
}
