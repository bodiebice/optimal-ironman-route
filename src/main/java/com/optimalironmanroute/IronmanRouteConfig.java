package com.optimalironmanroute;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup(IronmanRouteConfig.GROUP)
public interface IronmanRouteConfig extends Config
{
	String GROUP = "optimal-ironman-route";
	String SHOW_COMPLETED = "showCompleted";

	@ConfigItem(
		keyName = SHOW_COMPLETED,
		name = "Show completed steps",
		description = "Keep steps in the list after everything in them is done",
		position = 0
	)
	default boolean showCompleted()
	{
		return false;
	}

	@ConfigItem(
		keyName = SHOW_COMPLETED,
		name = "",
		description = ""
	)
	void setShowCompleted(boolean showCompleted);

	@ConfigItem(
		keyName = "continueDirections",
		name = "Continue to the next stop",
		description = "While following directions, ticking a task off starts directions to the guide's next stop."
			+ "<br>A path set by you or another plugin is left alone.",
		position = 1
	)
	default boolean continueDirections()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showOverlay",
		name = "Show box on the game screen",
		description = "Show the current step and its next tasks over the game",
		position = 2
	)
	default boolean showOverlay()
	{
		return false;
	}

	@Range(min = 1, max = 10)
	@ConfigItem(
		keyName = "overlayTasks",
		name = "Tasks in the box",
		description = "The most tasks to show in the box at once",
		position = 3
	)
	default int overlayTasks()
	{
		return 3;
	}
}
