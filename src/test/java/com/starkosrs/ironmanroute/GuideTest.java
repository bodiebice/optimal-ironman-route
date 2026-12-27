package com.starkosrs.ironmanroute;

import com.google.gson.Gson;
import com.starkosrs.ironmanroute.account.Tracker;
import com.starkosrs.ironmanroute.guide.Goal;
import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideLoader;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Quest;
import net.runelite.api.Skill;
import org.junit.Assert;
import org.junit.Test;

/**
 * Checks the bundled guide against the client's API, so that rebuilding it can't silently break tracking.
 */
public class GuideTest
{
	private final Guide guide = load();

	static Guide load()
	{
		try
		{
			return new GuideLoader(new Gson()).load();
		}
		catch (IOException e)
		{
			throw new AssertionError(e);
		}
	}

	@Test
	public void everyQuestIsKnownToTheClient()
	{
		Set<String> unknown = new HashSet<>(guide.getQuestNames());
		unknown.removeAll(Arrays.stream(Quest.values()).map(Quest::getName).collect(Collectors.toSet()));
		Assert.assertEquals(Set.of(), unknown);
	}

	@Test
	public void everyGoalCanBeChecked()
	{
		for (GuideStep step : guide.getSteps())
		{
			Assert.assertFalse(step.getTitle() + " is tracked by nothing", step.isTracked() && step.getGoals().isEmpty());
			for (Goal goal : step.getGoals())
			{
				Assert.assertNotNull(step.getTitle(), goal.getType());
				if (goal.getType() == Goal.Type.SKILL)
				{
					Skill.valueOf(goal.getName());
				}
				else if (goal.getType() == Goal.Type.TRACKER)
				{
					Tracker.valueOf(goal.getName());
				}
			}
		}
	}

	@Test
	public void idsAreUniqueAndSafeToSave()
	{
		Set<String> ids = new HashSet<>();
		for (GuideStep step : guide.getSteps())
		{
			Assert.assertTrue(step.getTitle(), ids.add(step.getId()));
			for (GuideItem item : step.getItems())
			{
				Assert.assertTrue(item.getText(), !item.isTask() || ids.add(item.getId()));
			}
		}
		ids.forEach(id -> Assert.assertTrue(id, id.matches("[0-9a-z]{6}")));
	}

	@Test
	public void noWikiMarkupIsLeft()
	{
		for (GuideStep step : guide.getSteps())
		{
			for (GuideItem item : step.getItems())
			{
				Assert.assertFalse(item.getText(), item.getText().matches(".*(\\[\\[|]]|\\{\\{|}}|'''|<[a-z/]).*"));
			}
		}
	}

	@Test
	public void questLinksOpenTheRightHelper()
	{
		Assert.assertEquals("Vampyre Slayer", guide.getHelperForPage("Vampyre Slayer"));
		Assert.assertEquals("RFD - Evil Dave", guide.getHelperForPage("Recipe for Disaster/Freeing Evil Dave"));
		Assert.assertNull("not a quest", guide.getHelperForPage("Silk"));
		Assert.assertNull("the page covers every tier", guide.getHelperForPage("Ardougne Diary"));
		Assert.assertNull("Quest Helper has no helper", guide.getHelperForPage("Learning the Ropes"));
	}

	@Test
	public void wikiLinks()
	{
		Assert.assertEquals("https://oldschool.runescape.wiki/w/Cook's_Assistant", WikiLinks.toUrl("Cook's Assistant"));
		Assert.assertEquals("https://oldschool.runescape.wiki/w/Recipe_for_Disaster/Freeing_Evil_Dave",
			WikiLinks.toUrl("Recipe for Disaster/Freeing Evil Dave"));
		Assert.assertEquals("https://oldschool.runescape.wiki/w/Kudos#Cleaning_finds", WikiLinks.toUrl("Kudos#Cleaning finds"));
	}
}
