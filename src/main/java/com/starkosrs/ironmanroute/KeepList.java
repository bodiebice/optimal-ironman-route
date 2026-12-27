package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideStep;
import com.starkosrs.ironmanroute.guide.KeepItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * What the player has collected for later steps and still needs, going by the lines of the guide they've done.
 */
public final class KeepList
{
	/** A step that needs an item. */
	@Value
	public static class Need
	{
		/** Null when the guide only says "future quests". */
		@Nullable
		GuideStep step;
		/** How many it needs, or null when the guide doesn't say. */
		@Nullable
		String amount;

		public String getTitle()
		{
			return step == null ? "Later quests" : step.getTitle();
		}

		/** How many it takes to be sure of having enough. */
		public int getEnough()
		{
			return amount == null ? 1 : Integer.parseInt(amount.split("-")[0]);
		}
	}

	@Value
	public static class Entry
	{
		KeepItem item;
		/** What needs it next. */
		Need next;
		/** What needs it after that. */
		List<Need> others;
	}

	private KeepList()
	{
	}

	/** Entries by the step that needs them next, in the guide's order. */
	public static List<Entry> of(RouteProgress progress)
	{
		Guide guide = progress.getGuide();
		List<Entry> entries = new ArrayList<>();
		for (GuideStep step : guide.getSteps())
		{
			for (GuideItem line : step.getItems())
			{
				if (line.getKeep().isEmpty() || !(line.isTask() ? progress.isTaskDone(line) : progress.isObjectiveDone(step)))
				{
					continue;
				}
				for (KeepItem item : line.getKeep())
				{
					List<Need> needs = item.getUses().stream()
						.filter(use -> use.getId() == null || !progress.isDone(use.getId()))
						.map(use -> new Need(use.getId() == null ? null : guide.getStepWith(use.getId()), use.getAmount()))
						.collect(Collectors.toList());
					if (!needs.isEmpty())
					{
						entries.add(new Entry(item, needs.get(0), needs.subList(1, needs.size())));
					}
				}
			}
		}
		// Sorting keeps the order of entries for the same step.
		entries.sort(Comparator.comparingInt(entry ->
			entry.getNext().getStep() == null ? Integer.MAX_VALUE : guide.getSteps().indexOf(entry.getNext().getStep())));
		return entries;
	}
}
