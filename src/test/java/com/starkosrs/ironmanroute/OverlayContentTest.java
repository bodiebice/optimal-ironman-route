package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.account.AccountState;
import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Assert;
import org.junit.Test;

public class OverlayContentTest
{
	private final Guide guide = GuideTest.load();

	/** The box with everything before a step done. */
	private OverlayContent at(String title, int maxTasks)
	{
		Set<String> ticks = new HashSet<>();
		for (GuideStep step : guide.getSteps())
		{
			if (step.getTitle().equals(title))
			{
				break;
			}
			ticks.addAll(new RouteProgress(guide, ticks, AccountState.EMPTY).withStepDone(step));
		}
		return OverlayContent.of(new RouteProgress(guide, ticks, new AccountState(Set.of(), Set.of(), Map.of(), 3, Set.of())),
			Training.UNKNOWN, maxTasks);
	}

	private static List<String> text(OverlayContent content)
	{
		return content.getLines().stream().map(OverlayContent.Line::getText).collect(Collectors.toList());
	}

	@Test
	public void showsTheNextTasksUnderTheirIntroduction()
	{
		OverlayContent content = at("Monk's Friend", 2);
		Assert.assertEquals("Monk's Friend", content.getTitle());
		List<String> lines = text(content);
		Assert.assertTrue(lines.toString(), lines.get(1).startsWith("- Get the bucket near Brother Cedric"));
		Assert.assertEquals("After completion of this quest:", lines.get(2));
		Assert.assertTrue(lines.toString(), lines.get(3).startsWith("- Take the lit candle"));
		Assert.assertEquals("and 5 more", lines.get(4));
	}

	@Test
	public void neverFillsTheScreen()
	{
		for (GuideStep step : guide.getSteps())
		{
			for (OverlayContent.Line line : at(step.getTitle(), 10).getLines())
			{
				Assert.assertTrue(line.getText(), line.getText().length() <= 115);
			}
		}
	}

	@Test
	public void goesAwayWhenTheRouteIsFinished()
	{
		Set<String> all = new HashSet<>();
		guide.getSteps().forEach(step -> all.addAll(new RouteProgress(guide, all, AccountState.EMPTY).withStepDone(step)));
		Assert.assertNull(OverlayContent.of(new RouteProgress(guide, all, AccountState.EMPTY), Training.UNKNOWN, 3));
	}
}
