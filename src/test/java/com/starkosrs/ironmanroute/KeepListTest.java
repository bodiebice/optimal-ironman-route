package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.account.AccountState;
import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideStep;
import com.starkosrs.ironmanroute.guide.KeepItem;
import com.starkosrs.ironmanroute.guide.KeepUse;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Assert;
import org.junit.Test;

public class KeepListTest
{
	private final Guide guide = GuideTest.load();

	private List<KeepList.Entry> keep(Set<String> ticks, String... finishedQuests)
	{
		AccountState account = new AccountState(Set.of(finishedQuests), Set.of(finishedQuests), Map.of(), 3, Set.of());
		return KeepList.of(new RouteProgress(guide, ticks, account));
	}

	private static List<String> names(List<KeepList.Entry> entries)
	{
		return entries.stream().map(entry -> entry.getItem().getName()).collect(Collectors.toList());
	}

	private String task(String text)
	{
		return guide.getSteps().stream().flatMap(step -> step.getItems().stream())
			.filter(item -> item.isTask() && item.getText().startsWith(text))
			.findFirst().orElseThrow(AssertionError::new).getId();
	}

	@Test
	public void nothingIsKeptBeforeItIsCollected()
	{
		Assert.assertEquals(List.of(), keep(Set.of()));
	}

	@Test
	public void anItemIsKeptFromItsTaskToItsQuest()
	{
		String poison = task("Pick up an extra bottle of rat poison");
		List<KeepList.Entry> entries = keep(Set.of(poison));
		Assert.assertEquals(List.of("Rat poison"), names(entries));
		Assert.assertEquals("Ratcatchers", entries.get(0).getNext().getTitle());
		Assert.assertEquals(List.of(), keep(Set.of(poison), "Ratcatchers"));
	}

	@Test
	public void theAmountIsWhatTheNextQuestNeeds()
	{
		String glass = task("Use the glassblowing pipe on one piece of glass");
		KeepList.Entry entry = keep(Set.of(glass)).get(0);
		Assert.assertEquals("Molten glass", entry.getItem().getName());
		Assert.assertEquals("Observatory Quest", entry.getNext().getTitle());
		Assert.assertEquals(1, entry.getNext().getEnough());
		Assert.assertEquals(4, entry.getOthers().size());

		entry = keep(Set.of(glass), "Observatory Quest", "Wanted!", "Horror from the Deep").get(0);
		Assert.assertEquals("Desert Treasure I", entry.getNext().getTitle());
		Assert.assertEquals(6, entry.getNext().getEnough());
		Assert.assertEquals(1, entry.getOthers().size());
	}

	@Test
	public void barsMadeIntoWireAreNoLongerKeptAsBars()
	{
		String bars = task("Complete the diary by talking to Two-pints");
		String wire = task("Before beginning the quest, create 7 bronze wire");
		String[] quests = {"Observatory Quest", "Prince Ali Rescue", "Doric's Quest"};
		Assert.assertEquals(7, keep(Set.of(bars), quests).get(0).getNext().getEnough());

		List<KeepList.Entry> entries = keep(Set.of(bars, wire), quests);
		Assert.assertEquals(Set.of("Bronze bar", "Bronze wire"), Set.copyOf(names(entries)));
		for (KeepList.Entry entry : entries)
		{
			boolean isWire = entry.getItem().getName().equals("Bronze wire");
			Assert.assertEquals(isWire ? "Shilo Village" : "The Tourist Trap", entry.getNext().getTitle());
		}
	}

	@Test
	public void rewardsAreKeptOnceTheQuestIsDone()
	{
		Assert.assertTrue(names(keep(Set.of(), "Daddy's Home")).contains("Oak plank"));
	}

	@Test
	public void itemsForUnnamedQuestsComeLastAndStay()
	{
		List<KeepList.Entry> entries = keep(Set.of(task("After speaking to Father Urhney"), task("Pick up an extra bottle of rat poison")));
		Assert.assertEquals(List.of("Rat poison", "Leather gloves"), names(entries));
		Assert.assertNull(entries.get(1).getNext().getStep());
	}

	@Test
	public void everyItemIsForSomethingLaterInTheGuide()
	{
		int count = 0;
		for (GuideStep step : guide.getSteps())
		{
			for (GuideItem line : step.getItems())
			{
				for (KeepItem item : line.getKeep())
				{
					count++;
					Assert.assertFalse(item.getName(), item.getUses().isEmpty());
					Assert.assertFalse(item.getName(), item.getIds().isEmpty());
					for (KeepUse use : item.getUses())
					{
						Assert.assertTrue(item.getName(), new KeepList.Need(null, use.getAmount()).getEnough() > 0);
						if (use.getId() == null)
						{
							continue;
						}
						Assert.assertNotNull(item.getName(), guide.getStepWith(use.getId()));
						Assert.assertTrue(item.getName(),
							guide.getSteps().indexOf(guide.getStepWith(use.getId())) >= guide.getSteps().indexOf(step));
					}
				}
			}
		}
		Assert.assertTrue("only " + count, count > 150);
	}
}
