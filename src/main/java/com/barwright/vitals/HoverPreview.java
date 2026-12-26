package com.barwright.vitals;

import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;

/** Works out what the item under the mouse would restore. Client thread only. */
@Singleton
public class HoverPreview
{
	@Inject
	HoverPreview(Client client)
	{
	}

	/** Null when nothing relevant is hovered. Cheap to call for every bar on every frame. */
	@Nullable
	public Preview get(BarType type)
	{
		return null;
	}
}
