package com.starkosrs.ironmanroute.guide;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.Getter;

@Getter
public class Guide
{
	@Getter
	public static class Source
	{
		private String title;
		private String url;
		private long revision;
		private String date;
		private String license;
		private String licenseUrl;
	}

	private Source source;
	private List<GuideStep> steps;

	private transient Map<String, String> helpersByPage;
	private transient Map<String, GuideStep> stepsById;

	/**
	 * Quest Helper's name for the quest or diary on a wiki page, if the route includes it.
	 */
	@Nullable
	public String getHelperForPage(String page)
	{
		if (helpersByPage == null)
		{
			helpersByPage = new HashMap<>();
			for (GuideStep step : steps)
			{
				// Diary tiers share one page, so the page alone doesn't say which helper is meant.
				if (step.getHelper() != null && step.getKind() != GuideStep.Kind.DIARY)
				{
					helpersByPage.putIfAbsent(step.getPage(), step.getHelper());
				}
			}
		}
		return helpersByPage.get(page);
	}

	/** The step with an id, or the one that has the task with it. */
	public GuideStep getStepWith(String id)
	{
		if (stepsById == null)
		{
			stepsById = new HashMap<>();
			for (GuideStep step : steps)
			{
				stepsById.put(step.getId(), step);
				step.getItems().stream().filter(GuideItem::isTask).forEach(task -> stepsById.put(task.getId(), step));
			}
		}
		return stepsById.get(id);
	}

	/** Ids of every item the guide says to keep. */
	public Set<Integer> getKeepIds()
	{
		Set<Integer> ids = new HashSet<>();
		steps.forEach(step -> step.getItems().forEach(line -> line.getKeep().forEach(item -> ids.addAll(item.getIds()))));
		return ids;
	}

	/**
	 * Names of every quest whose state decides something in the guide.
	 */
	public Set<String> getQuestNames()
	{
		Set<String> names = new HashSet<>();
		for (GuideStep step : steps)
		{
			step.getGoals().forEach(goal -> addQuest(names, goal));
			step.getItems().forEach(item -> addQuest(names, item.getGoal()));
		}
		return names;
	}

	private static void addQuest(Set<String> names, @Nullable Goal goal)
	{
		if (goal != null && (goal.getType() == Goal.Type.QUEST || goal.getType() == Goal.Type.QUEST_STARTED))
		{
			names.add(goal.getName());
		}
	}
}
