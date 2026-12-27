package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * What the box on the game screen says: the current step, and the tasks to do next.
 */
@Value
class OverlayContent
{
	/** Enough to recognise a task. The sidebar has the rest. */
	private static final int MAX_TASK_LENGTH = 110;

	@Value
	static class Line
	{
		String text;
		/** Introduces the tasks below it, such as "While in Port Sarim:". */
		boolean introduction;
	}

	String title;
	List<Line> lines;

	/** Null when the route is finished. */
	@Nullable
	static OverlayContent of(RouteProgress progress, Training training, int maxTasks)
	{
		GuideStep step = progress.getCurrentStep();
		if (step == null)
		{
			return null;
		}

		List<Line> lines = new ArrayList<>();
		if (!progress.isObjectiveDone(step))
		{
			String status = training.describe(step, progress.getAccount());
			if (status != null)
			{
				lines.add(new Line(status, false));
			}
			else if (step.getLocation() != null)
			{
				lines.add(new Line(step.getLocation(), true));
			}
		}

		int shown = 0;
		int more = 0;
		GuideItem introduction = null;
		for (GuideItem item : step.getItems())
		{
			if (!item.isTask() || progress.isTaskDone(item))
			{
				continue;
			}
			if (shown == maxTasks)
			{
				more++;
				continue;
			}
			GuideItem above = step.getIntroduction(item);
			if (above != null && above != introduction)
			{
				lines.add(new Line(shorten(above.getText()), true));
			}
			introduction = above;
			lines.add(new Line("- " + shorten(item.getText()), false));
			shown++;
		}
		if (more > 0)
		{
			lines.add(new Line("and " + more + " more", true));
		}
		return new OverlayContent(step.getTitle(), lines);
	}

	private static String shorten(String text)
	{
		if (text.length() <= MAX_TASK_LENGTH)
		{
			return text;
		}
		return text.substring(0, text.lastIndexOf(' ', MAX_TASK_LENGTH)) + "...";
	}
}
