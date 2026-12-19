package com.createengines.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.createengines.advancement.Milestone;
import com.createengines.engine.topology.CarburettorFit;

class CarburetorMilestoneTest {

	@Test
	void onlyARunningCarburettedEngineEarnsIt() {
		assertEquals(Set.of(Milestone.CARBURETOR_ENGINE), EngineMilestones.reachedCarburetor(true));
		assertTrue(EngineMilestones.reachedCarburetor(false).isEmpty());
	}

	@Test
	void theVenturiTakesEightPercentOfTheFlow() {
		assertEquals(0.92, CarburettorFit.FLOW, 0);
	}
}
