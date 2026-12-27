package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.account.AccountState;
import com.starkosrs.ironmanroute.account.Tracker;
import com.starkosrs.ironmanroute.guide.Goal;
import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Skill;
import org.junit.Assert;
import org.junit.Test;

public class RouteProgressTest
{
	private final Guide guide = GuideTest.load();

	private GuideStep step(String title)
	{
		return guide.getSteps().stream().filter(s -> s.getTitle().equals(title)).findFirst().orElseThrow(AssertionError::new);
	}

	private RouteProgress progress(Set<String> ticks, AccountState account)
	{
		return new RouteProgress(guide, ticks, account);
	}

	private static AccountState finished(String... quests)
	{
		return new AccountState(Set.of(quests), Set.of(quests), Map.of(), 3, Set.of());
	}

	@Test
	public void newAccountStartsAtTheBeginning()
	{
		RouteProgress progress = progress(Set.of(), AccountState.EMPTY);
		Assert.assertEquals("Learning the Ropes", progress.getCurrentStep().getTitle());
		Assert.assertEquals(0, progress.countComplete());
	}

	@Test
	public void finishingTheQuestLeavesItsTasksToDo()
	{
		GuideStep cook = step("Cook's Assistant");
		RouteProgress progress = progress(Set.of(), finished("Cook's Assistant"));
		Assert.assertTrue(progress.isObjectiveDone(cook));
		Assert.assertFalse(progress.isComplete(cook));

		progress = progress(progress.withStepDone(cook), finished("Cook's Assistant"));
		Assert.assertTrue(progress.isComplete(cook));
		Assert.assertFalse("the game confirmed it, so there's nothing to save", progress.getTicks().contains(cook.getId()));
	}

	@Test
	public void clearingAStepOnlyClearsThatStep()
	{
		GuideStep cook = step("Cook's Assistant");
		GuideStep sheep = step("Sheep Shearer");
		RouteProgress progress = progress(Set.of(), AccountState.EMPTY);
		progress = progress(progress.withStepDone(cook), AccountState.EMPTY);
		progress = progress(progress.withStepDone(sheep), AccountState.EMPTY);
		progress = progress(progress.withStepCleared(cook), AccountState.EMPTY);
		Assert.assertFalse(progress.isObjectiveDone(cook));
		Assert.assertTrue(progress.isComplete(sheep));
	}

	@Test
	public void startingAQuestTicksOnlyTheTaskThatSaysSo()
	{
		AccountState account = new AccountState(Set.of("Daddy's Home"), Set.of(), Map.of(), 3, Set.of());
		RouteProgress progress = progress(Set.of(), account);
		Set<String> done = step("Gertrude's Cat").getItems().stream()
			.filter(GuideItem::isTask).filter(progress::isTaskDone).map(GuideItem::getText).collect(Collectors.toSet());
		Assert.assertEquals(1, done.size());
		Assert.assertTrue(done.iterator().next().startsWith("Start Daddy's Home by talking to Marlo"));
	}

	@Test
	public void trainingFollowsRealLevels()
	{
		GuideStep train = step("Train Thieving to 21");
		Assert.assertFalse(progress(Set.of(), withLevel(20)).isComplete(train));
		Assert.assertTrue(progress(Set.of(), withLevel(21)).isComplete(train));
	}

	private static AccountState withLevel(int thieving)
	{
		return new AccountState(Set.of(), Set.of(), Map.of(Skill.THIEVING, thieving), 3, Set.of());
	}

	@Test
	public void allEasyDiariesNeedsEveryRegion()
	{
		GuideStep all = step("All Easy Achievement Diaries");
		Set<Tracker> easy = Arrays.stream(Tracker.values())
			.filter(t -> t.name().startsWith("DIARY_") && t.name().endsWith("_EASY")).collect(Collectors.toSet());
		Assert.assertEquals(12, easy.size());
		Assert.assertTrue(progress(Set.of(), withTrackers(easy)).isObjectiveDone(all));
		easy.remove(Tracker.DIARY_WILDERNESS_EASY);
		Assert.assertFalse(progress(Set.of(), withTrackers(easy)).isObjectiveDone(all));
	}

	private static AccountState withTrackers(Set<Tracker> trackers)
	{
		return new AccountState(Set.of(), Set.of(), Map.of(), 3, trackers);
	}

	@Test
	public void finishedQuestProvesItsPartialStep()
	{
		GuideStep partial = step("Partially complete: Dwarf Cannon");
		Assert.assertFalse(progress(Set.of(), AccountState.EMPTY).isComplete(partial));
		Assert.assertTrue(progress(Set.of(), finished("Dwarf Cannon")).isComplete(partial));
	}

	@Test
	public void catchingUpStillShowsQuestsThatWereSkipped()
	{
		GuideStep target = step("Fight Arena");
		String[] before = guide.getSteps().stream()
			.limit(guide.getSteps().indexOf(target))
			.flatMap(s -> s.getGoals().stream())
			.filter(g -> g.getType() == Goal.Type.QUEST)
			.map(Goal::getName)
			.distinct()
			.filter(name -> !name.equals("Clock Tower"))
			.toArray(String[]::new);
		AccountState account = new AccountState(Set.of(before), Set.of(before), Map.of(), 3,
			Set.of(Tracker.DIARY_ARDOUGNE_EASY, Tracker.STRONGHOLD_THIRD_FLOOR));

		RouteProgress progress = progress(progress(Set.of(), account).withEverythingBeforeDone(target), account);
		Assert.assertEquals("Clock Tower", progress.getCurrentStep().getTitle());
		progress = progress(progress.withStepDone(step("Clock Tower")), account);
		Assert.assertEquals("Fight Arena", progress.getCurrentStep().getTitle());
	}

	@Test
	public void routeEnds()
	{
		RouteProgress progress = progress(Set.of(), AccountState.EMPTY);
		for (GuideStep step : guide.getSteps())
		{
			progress = progress(progress.withStepDone(step), AccountState.EMPTY);
		}
		Assert.assertNull(progress.getCurrentStep());
		Assert.assertEquals(guide.getSteps().size(), progress.countComplete());
	}
}
