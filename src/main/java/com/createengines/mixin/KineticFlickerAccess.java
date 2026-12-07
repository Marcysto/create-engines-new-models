package com.createengines.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

/**
 * Create's flicker tally, which it keeps private and gives no setter. {@link com.createengines.engine.FlickerBudget} hands
 * back what one of the mod's own speed changes added. Where the mixin does not apply, a block is not an instance of this and
 * nothing is handed back: the speeds then simply wait on the budget as before.
 */
@Mixin(value = KineticBlockEntity.class, remap = false)
public interface KineticFlickerAccess {

	@Accessor("flickerTally")
	int createEngines$tally();

	@Accessor("flickerTally")
	void createEngines$setTally(int tally);
}
