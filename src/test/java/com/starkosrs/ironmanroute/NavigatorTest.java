package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.account.AccountState;
import com.starkosrs.ironmanroute.guide.Destination;
import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Assert;
import org.junit.Test;

public class NavigatorTest
{
	private final Guide guide = GuideTest.load();
	private final List<String> sent = new ArrayList<>();
	private final Set<String> ticks = new HashSet<>();
	private final Set<String> started = new HashSet<>();
	private final Set<String> finished = new HashSet<>();

	private final Navigator navigator = new Navigator(new ShortestPathBridge(null, null, null)
	{
		@Override
		void show(Destination destination)
		{
			sent.add("show " + destination.getName());
		}

		@Override
		void showIfFree(Destination destination)
		{
			sent.add("next " + destination.getName());
		}

		@Override
		void clear()
		{
			sent.add("clear");
		}
	});

	private RouteProgress progress()
	{
		return new RouteProgress(guide, Set.copyOf(ticks), new AccountState(Set.copyOf(started), Set.copyOf(finished), Map.of(), 3, Set.of()));
	}

	private GuideStep step(String title)
	{
		return guide.getSteps().stream().filter(s -> s.getTitle().equals(title)).findFirst().orElseThrow(AssertionError::new);
	}

	private static GuideItem item(GuideStep step, String text)
	{
		return step.getItems().stream().filter(i -> i.getText().startsWith(text)).findFirst().orElseThrow(AssertionError::new);
	}

	private void tick(GuideStep step, GuideItem task)
	{
		ticks.add(task.getId());
		navigator.update(progress());
		navigator.advance(progress(), step, task);
	}

	private void expect(String... messages)
	{
		Assert.assertEquals(Arrays.asList(messages), sent);
		sent.clear();
	}

	@Test
	public void goesOnAfterArrivingAndTicking()
	{
		GuideStep ropes = step("Learning the Ropes");
		GuideItem spade = item(ropes, "Buy a spade");
		navigator.start(spade.getTo());
		navigator.onGone(spade.getTo(), true);
		Assert.assertNull(navigator.getDestination());
		tick(ropes, spade);
		expect("show Lumbridge General Store", "next The Sheared Ram");
	}

	@Test
	public void goesOnWhenTickedOnTheWay()
	{
		GuideStep ropes = step("Learning the Ropes");
		GuideItem spade = item(ropes, "Buy a spade");
		navigator.start(spade.getTo());
		tick(ropes, spade);
		expect("show Lumbridge General Store", "clear", "next The Sheared Ram");
	}

	@Test
	public void staysPutWithoutDirectionsToFollow()
	{
		GuideStep ropes = step("Learning the Ropes");
		GuideItem spade = item(ropes, "Buy a spade");
		tick(ropes, spade);
		expect();

		// Stopped by the player, or replaced by someone else's path.
		GuideItem veos = item(ropes, "Start X Marks");
		navigator.start(veos.getTo());
		navigator.stop();
		tick(ropes, item(ropes, "Pickpocket"));
		expect("show The Sheared Ram", "clear");
		navigator.start(veos.getTo());
		navigator.onGone(veos.getTo(), false);
		tick(ropes, item(ropes, "Dig by Bob's"));
		expect("show The Sheared Ram");
	}

	@Test
	public void tickingSomethingElseKeepsTheCurrentDirections()
	{
		GuideStep ropes = step("Learning the Ropes");
		navigator.start(item(ropes, "Learn your age").getTo());
		tick(ropes, item(ropes, "Pickpocket"));
		expect("show Hans");
	}

	@Test
	public void tasksForAfterTheQuestWaitForIt()
	{
		GuideStep monk = step("Monk's Friend");
		GuideItem bucket = item(monk, "Get the bucket");
		started.add("Monk's Friend");
		navigator.start(bucket.getTo() != null ? bucket.getTo() : monk.getTo());
		sent.clear();
		navigator.onGone(navigator.getDestination(), true);
		tick(monk, bucket);
		expect();

		finished.add("Monk's Friend");
		navigator.advance(progress(), monk, null);
		expect("next Ardougne Monastery");
	}

	@Test
	public void neverGoesIntoTheWildernessByItself()
	{
		GuideStep abyss = step("Partially complete: Enter the Abyss");
		GuideStep runes = step("Rune Mysteries");
		RouteProgress before = new RouteProgress(guide, Set.of(), AccountState.EMPTY);
		ticks.addAll(before.withEverythingBeforeDone(abyss));
		guide.getSteps().subList(0, guide.getSteps().indexOf(abyss)).forEach(s -> ticks.add(s.getId()));
		Assert.assertSame(abyss, progress().getCurrentStep());
		Assert.assertTrue(NextStop.after(progress(), runes, null).isInWilderness());

		navigator.start(runes.getTo() != null ? runes.getTo() : step("Demon Slayer").getTo());
		navigator.update(progress());
		sent.clear();
		navigator.advance(progress(), runes, null);
		expect();
	}

	@Test
	public void aStopThatComesTooLateIsRemoved()
	{
		Destination veos = item(step("Learning the Ropes"), "Start X Marks").getTo();
		navigator.stop();
		sent.clear();
		navigator.onShown(veos);
		Assert.assertNull(navigator.getDestination());
		expect("clear");
	}
}
