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
		description = "Keep finished steps in the list",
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
		description = "When you finish a task while following directions, get directions to the next one."
			+ "<br>Won't replace a path set by you or another plugin.",
		position = 1
	)
	default boolean continueDirections()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showOverlay",
		name = "Show overlay",
		description = "Show the current step and next tasks on the game screen",
		position = 2
	)
	default boolean showOverlay()
	{
		return true;
	}

	@Range(min = 1, max = 10)
	@ConfigItem(
		keyName = "overlayTasks",
		name = "Tasks in overlay",
		description = "Maximum number of tasks to show in the overlay",
		position = 3
	)
	default int overlayTasks()
	{
		return 3;
	}
}
