package com.createengines.content;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;

/**
 * What the game thread last asked of a note, with what follows from it worked out there (the closest two firings, each
 * firing's weight, the tone and the strokes), so the audio thread allocates nothing. One object, so the audio thread never
 * sees the parts of two. The game asks every tick, mostly with the same firings, so the two parts that cost real work and
 * follow from the firings alone are kept from the last time. Pure Java, so it is tested.
 */
record NotePrepared(Params params, float closest, int outlets, float[] lope, float depth, NoteTimbre timbre,
					NoteStrokes strokes) {

	/** @param before what was last prepared, or null for nothing to keep parts of */
	static NotePrepared of(Params clean, NotePrepared before) {
		int ringing = Math.min(EngineNoteSynth.MOST_OUTLETS, clean.voice().outlets());
		// The strokes remember the firings they were made from, so a list changed where it lies is still seen as changed
		boolean sameFirings = before != null && before.strokes.isFor(clean.firingAngles());
		float[] lope = sameFirings && java.util.Arrays.equals(clean.voice().outlet(), before.params.voice().outlet())
			? before.lope
			: EngineNoteVoicing.lope(clean.firingAngles(), clean.voice().outlet());
		return new NotePrepared(clean, NoteInput.closest(clean.firingAngles()), ringing, lope,
			EngineNoteVoicing.depth(clean.firingAngles().length), NoteTimbre.of(lope,
				NoteInput.meanRun(clean.voice(), ringing), NoteInput.unequalRuns(clean.voice(), ringing),
				clean.voice().ignition() == Ignition.COMPRESSION, clean.voice().rotary()),
			sameFirings ? before.strokes : NoteStrokes.of(clean.firingAngles()));
	}
}
