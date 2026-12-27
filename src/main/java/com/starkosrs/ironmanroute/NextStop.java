package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.guide.Destination;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.util.List;
import java.util.regex.Pattern;
import javax.annotation.Nullable;

/**
 * Finds where the guide leads next. It never skips ahead: when the next thing to do has no place of its own,
 * there is no next stop until that is done.
 */
final class NextStop
{
	private static final Pattern AFTER_QUEST =
		Pattern.compile("^(After|Once) (the |this )?(completion|completing|quest|finishing)\\b.*", Pattern.DOTALL);
	private static final Pattern BEFORE_QUEST =
		Pattern.compile("^(Before|On (the|your) way) .*", Pattern.DOTALL);

	private NextStop()
	{
	}

	/**
	 * @param task what was just done in the step, or null for its quest or other objective
	 */
	@Nullable
	static Destination after(RouteProgress progress, GuideStep step, @Nullable GuideItem task)
	{
		GuideItem next = nextTask(progress, step, task);
		if (next != null)
		{
			return stopFor(progress, step, next, task);
		}
		if (!progress.isObjectiveDone(step))
		{
			return progress.needsDirections(step) ? step.getTo() : null;
		}

		GuideStep current = progress.getCurrentStep();
		if (current == null)
		{
			return null;
		}
		next = nextTask(progress, current, null);
		// A quest usually has to be started before its tasks come up, unless the guide says otherwise.
		boolean questFirst = progress.needsDirections(current)
			&& (next == null || !matches(BEFORE_QUEST, current, next));
		return questFirst ? current.getTo() : next == null ? null : stopFor(progress, current, next, null);
	}

	/** The first open task below the last one, or else above it. */
	@Nullable
	private static GuideItem nextTask(RouteProgress progress, GuideStep step, @Nullable GuideItem last)
	{
		List<GuideItem> items = step.getItems();
		int start = last == null ? 0 : items.indexOf(last) + 1;
		for (int i = 0; i < items.size(); i++)
		{
			GuideItem item = items.get((start + i) % items.size());
			if (item.isTask() && !progress.isTaskDone(item))
			{
				return item;
			}
		}
		return null;
	}

	@Nullable
	private static Destination stopFor(RouteProgress progress, GuideStep step, GuideItem task, @Nullable GuideItem last)
	{
		if (!progress.isObjectiveDone(step) && matches(AFTER_QUEST, step, task))
		{
			return progress.needsDirections(step) ? step.getTo() : null;
		}
		if (task.getTo() != null)
		{
			return task.getTo();
		}
		// "While in Keldagrim, buy:" has the place, and the things to buy don't. Once is enough.
		GuideItem introduction = step.getIntroduction(task);
		boolean alreadyThere = introduction == null || last != null && step.getIntroduction(last) == introduction;
		return alreadyThere ? null : introduction.getTo();
	}

	private static boolean matches(Pattern pattern, GuideStep step, GuideItem task)
	{
		GuideItem introduction = step.getIntroduction(task);
		return pattern.matcher(task.getText()).matches()
			|| introduction != null && pattern.matcher(introduction.getText()).matches();
	}
}
