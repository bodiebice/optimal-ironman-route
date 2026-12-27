package com.starkosrs.ironmanroute.guide;

import lombok.Getter;
import net.runelite.api.coords.WorldPoint;

/**
 * Where a step or task takes place. Each belongs to one step or task, so they are compared by identity.
 */
@Getter
public class Destination
{
	private static final String WILDERNESS = "(Wilderness)";

	/** Ends in "(Wilderness)" when it lies there. */
	private String name;
	private int x;
	private int y;
	private int plane;

	public boolean isInWilderness()
	{
		return name.endsWith(WILDERNESS);
	}

	public WorldPoint getPoint()
	{
		return new WorldPoint(x, y, plane);
	}
}
