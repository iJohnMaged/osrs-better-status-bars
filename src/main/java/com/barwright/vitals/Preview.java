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
}
