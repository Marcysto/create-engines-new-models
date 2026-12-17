package com.createengines.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.createengines.advancement.Milestone;

class PlasmaMilestoneTest {

	@Test
	void onlyARunningPlasmaEngineEarnsIt() {
		assertEquals(Set.of(Milestone.PLASMA_ENGINE), EngineMilestones.reachedPlasma(true));
		assertTrue(EngineMilestones.reachedPlasma(false).isEmpty());
	}
}
