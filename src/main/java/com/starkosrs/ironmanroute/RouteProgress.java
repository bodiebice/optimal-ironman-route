package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.account.AccountState;
import com.starkosrs.ironmanroute.guide.Destination;
import com.starkosrs.ironmanroute.guide.Goal;
import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * Where the player is in the route: what the game confirms, plus what they ticked themselves.
 */
@Value
public class RouteProgress
{
	Guide guide;
	Set<String> ticks;
	AccountState account;

	/** Confirmed by the game, so it can't be unticked. */
	public boolean isConfirmed(GuideItem task)
	{
		return task.getGoal() != null && task.getGoal().isMet(account);
	}

	/** Confirmed by the game, so it can't be unticked. */
	public boolean isConfirmed(GuideStep step)
	{
		return !step.getGoals().isEmpty() && step.getGoals().stream().allMatch(goal -> goal.isMet(account));
	}

	public boolean isTaskDone(GuideItem task)
	{
		return ticks.contains(task.getId()) || isConfirmed(task);
	}

	public boolean isObjectiveDone(GuideStep step)
	{
		return ticks.contains(step.getId()) || isConfirmed(step);
	}

	/** Whether a task, or a step's objective, is done. */
	public boolean isDone(String id)
	{
		GuideStep step = guide.getStepWith(id);
		return step.getId().equals(id)
			? isObjectiveDone(step)
			: step.getItems().stream().anyMatch(item -> id.equals(item.getId()) && isTaskDone(item));
	}

	/**
	 * A step is only over when its tasks are too: many of them come after the quest is finished.
	 */
	public boolean isComplete(GuideStep step)
	{
		return isObjectiveDone(step)
			&& step.getItems().stream().filter(GuideItem::isTask).allMatch(this::isTaskDone);
	}

	/**
	 * Whether a step's destination is still of use: once its quest has started, Quest Helper knows better.
	 */
	public boolean needsDirections(GuideStep step)
	{
		return step.getTo() != null && !isObjectiveDone(step) && step.getGoals().stream()
			.noneMatch(goal -> goal.getType() == Goal.Type.QUEST && account.getStartedQuests().contains(goal.getName()));
	}

	/** Whether an item's destination is still of use. An introduction's is until the whole step is done. */
	public boolean needsDirections(GuideStep step, GuideItem item)
	{
		return item.getTo() != null && !(item.isTask() ? isTaskDone(item) : isComplete(step));
	}

	public boolean needsDirections(Destination destination)
	{
		return guide.getSteps().stream().anyMatch(step -> step.getTo() == destination
			? needsDirections(step)
			: step.getItems().stream().anyMatch(item -> item.getTo() == destination && needsDirections(step, item)));
	}

	@Nullable
	public GuideStep getCurrentStep()
	{
		return guide.getSteps().stream().filter(step -> !isComplete(step)).findFirst().orElse(null);
	}

	public long countComplete()
	{
		return guide.getSteps().stream().filter(this::isComplete).count();
	}

	/** The ticks after marking everything in a step as done. */
	public Set<String> withStepDone(GuideStep step)
	{
		Set<String> result = new HashSet<>(ticks);
		if (!isConfirmed(step))
		{
			result.add(step.getId());
		}
		addTasks(result, step);
		return result;
	}

	/** The ticks after clearing everything in a step. */
	public Set<String> withStepCleared(GuideStep step)
	{
		Set<String> result = new HashSet<>(ticks);
		result.remove(step.getId());
		step.getItems().stream().filter(GuideItem::isTask).map(GuideItem::getId).forEach(result::remove);
		return result;
	}

	/**
	 * The ticks after catching up to a step on an account that didn't use the plugin from the start.
	 * Quests, levels and diaries that the game says are unfinished stay open, so a real gap still shows.
	 */
	public Set<String> withEverythingBeforeDone(GuideStep target)
	{
		Set<String> result = new HashSet<>(ticks);
		for (GuideStep step : guide.getSteps())
		{
			if (step.getId().equals(target.getId()))
			{
				break;
			}
			if (!step.isTracked())
			{
				result.add(step.getId());
			}
			addTasks(result, step);
		}
		return result;
	}

	private static void addTasks(Set<String> ticks, GuideStep step)
	{
		step.getItems().stream().filter(GuideItem::isTask).map(GuideItem::getId).forEach(ticks::add);
	}
}
