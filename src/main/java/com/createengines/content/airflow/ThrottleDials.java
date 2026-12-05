package com.createengines.content.airflow;

/** Where the throttle body's two dials sit on its housing, in sixteenths of a block. Plain numbers, so a test can hold them to the model. */
final class ThrottleDials {

	/** How far out the housing's faces stand: {@code PartBoxes.THROTTLE_BODY}'s first box ends here. */
	static final double HOUSING = 12;
	static final double IDLE_HEIGHT = 4.6;
	static final double WIDE_HEIGHT = 11;

	private ThrottleDials() {
	}
}
