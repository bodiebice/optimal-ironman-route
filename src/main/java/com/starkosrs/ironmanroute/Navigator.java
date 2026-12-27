package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.guide.Destination;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideStep;
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.Getter;

/**
 * Decides where directions lead: to the pin that was clicked, and from there on to the guide's next stop if
 * the player wants that. Used on the EDT.
 */
class Navigator
{
	private final ShortestPathBridge shortestPath;

	/** Where directions are being shown to, if anywhere. */
	@Getter
	@Nullable
	private Destination destination;
	/** Whether the player is following directions, also between two stops. */
	private boolean following;

	@Inject
	Navigator(ShortestPathBridge shortestPath)
	{
		this.shortestPath = shortestPath;
	}

	void start(Destination destination)
	{
		this.destination = destination;
		following = true;
		shortestPath.show(destination);
	}

	void stop()
	{
		destination = null;
		following = false;
		shortestPath.clear();
	}

	/** Our path to a destination is no longer shown. */
	void onGone(Destination gone, boolean arrived)
	{
		if (destination == gone)
		{
			destination = null;
			// Someone who picked another path, or removed ours, doesn't want ours back.
			following = arrived;
		}
	}

	/** Our path to a destination that was asked for with {@link #advance} is shown. */
	void onShown(Destination shown)
	{
		if (following)
		{
			destination = shown;
		}
		else
		{
			shortestPath.clear();
		}
	}

	/** Ends directions to something that has been done. */
	void update(RouteProgress progress)
	{
		if (destination != null && !progress.needsDirections(destination))
		{
			destination = null;
			shortestPath.clear();
		}
	}

	/**
	 * Goes on to the next stop after something in a step was done.
	 *
	 * @param task what was done, or null for the step's quest or other objective
	 */
	void advance(RouteProgress progress, GuideStep step, @Nullable GuideItem task)
	{
		if (!following || destination != null && progress.needsDirections(destination))
		{
			return;
		}
		Destination next = NextStop.after(progress, step, task);
		// Going into the Wilderness always takes a click.
		if (next != null && !next.isInWilderness())
		{
			// Whatever else is being shown by now, such as a path from Quest Helper, stays.
			shortestPath.showIfFree(next);
		}
	}
}
