package com.createengines.forge.shim;

/** A block entity whose block's item keeps part of its state (wear, a failure) when it is broken and placed again. */
public interface CarriesItemData {

	void collectImplicitComponents(CarriedData data);

	void applyImplicitComponents(CarriedData data);
}
