package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.account.AccountState;
import com.starkosrs.ironmanroute.guide.Destination;
import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Assert;
import org.junit.Test;

public class DirectionsTest
{
	private final Guide guide = GuideTest.load();

	private GuideStep step(String title)
	{
		return guide.getSteps().stream().filter(s -> s.getTitle().equals(title)).findFirst().orElseThrow(AssertionError::new);
	}

	private static GuideItem item(GuideStep step, String text)
	{
		return step.getItems().stream().filter(i -> i.getText().startsWith(text)).findFirst().orElseThrow(AssertionError::new);
	}

	private List<Destination> destinations()
	{
		List<Destination> all = new ArrayList<>();
		for (GuideStep step : guide.getSteps())
		{
			all.add(step.getTo());
			step.getItems().forEach(item -> all.add(item.getTo()));
		}
		all.removeIf(destination -> destination == null);
		return all;
	}

	@Test
	public void destinationsAreOnTheMap()
	{
		Assert.assertTrue("only " + destinations().size(), destinations().size() > 400);
		for (Destination to : destinations())
		{
			Assert.assertFalse(to.getName().isEmpty());
			Assert.assertTrue(to.getName(), to.getX() >= 1024 && to.getX() < 4096 && to.getY() >= 1200 && to.getY() < 12800);
			Assert.assertTrue(to.getName(), to.getPlane() >= 0 && to.getPlane() < 4);
		}
	}

	@Test
	public void theWildernessIsNeverASurprise()
	{
		int inWilderness = 0;
		for (Destination to : destinations())
		{
			boolean wilderness = to.getX() >= 2944 && to.getX() < 3392
				&& (to.getY() >= 3523 && to.getY() < 3968 || to.getY() >= 9920 && to.getY() < 10368);
			Assert.assertEquals(to.getName(), wilderness, to.getName().endsWith("(Wilderness)"));
			inWilderness += wilderness ? 1 : 0;
		}
		// Only the Mage of Zamorak, to start Enter the Abyss. Look at any other before allowing it here.
		Assert.assertEquals(3, inWilderness);
	}

	@Test
	public void directionsAreOfferedUntilDone()
	{
		GuideStep cook = step("Cook's Assistant");
		GuideItem fred = item(cook, "Before returning to the Cook");
		RouteProgress progress = new RouteProgress(guide, Set.of(), AccountState.EMPTY);
		Assert.assertTrue(progress.needsDirections(cook));
		Assert.assertTrue(progress.needsDirections(fred.getTo()));

		AccountState started = new AccountState(Set.of("Cook's Assistant"), Set.of(), Map.of(), 3, Set.of());
		progress = new RouteProgress(guide, Set.of(fred.getId()), started);
		Assert.assertFalse("the quest has started", progress.needsDirections(cook.getTo()));
		Assert.assertFalse("the task is ticked", progress.needsDirections(fred.getTo()));
		Assert.assertFalse("no place in particular", progress.needsDirections(cook, item(cook, "Gather the egg")));
	}

	@Test
	public void introductionsLeadSomewhereUntilTheStepIsDone()
	{
		GuideStep daughter = step("Mountain Daughter");
		GuideItem shop = item(daughter, "While in Keldagrim, buy");
		RouteProgress progress = new RouteProgress(guide, Set.of(), AccountState.EMPTY);
		Assert.assertEquals("Gunslik's Assorted Items", shop.getTo().getName());
		Assert.assertTrue(progress.needsDirections(shop.getTo()));
		progress = new RouteProgress(guide, progress.withStepDone(daughter), AccountState.EMPTY);
		Assert.assertFalse(progress.needsDirections(shop.getTo()));
	}
}
