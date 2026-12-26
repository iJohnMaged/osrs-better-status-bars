package com.barwright.vitals;

import lombok.Value;

/** What the hovered item would do to one bar. */
@Value
public class Preview
{
	/** Reading right after using it. */
	int after;
	/** Reading once a delayed second heal lands; same as after when there is none. */
	int afterDelayed;
	/** Points lost to the cap. */
	int wasted;
	/** True when the item can give less than shown (random effects show the maximum). */
	boolean upTo;
}
