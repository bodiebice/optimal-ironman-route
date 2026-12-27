package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.account.AccountState;
import com.starkosrs.ironmanroute.guide.Goal;
import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Skill;
import org.junit.Assert;
import org.junit.Test;

public class TrainingTest
{
	private final Guide guide = GuideTest.load();

	private GuideStep step(String title)
	{
		return guide.getSteps().stream().filter(s -> s.getTitle().equals(title)).findFirst().orElseThrow(AssertionError::new);
	}

	private static AccountState levels(Map<Skill, Integer> levels, int combat)
	{
		return new AccountState(Set.of(), Set.of(), levels, combat, Set.of());
	}

	@Test
	public void showsWhatIsLeft()
	{
		// Level 21 takes 5,018 experience.
		Training training = new Training(Map.of(Skill.THIEVING, 3000));
		Assert.assertEquals("Level 17 of 21, 2,018 XP to go",
			training.describe(step("Train Thieving to 21"), levels(Map.of(Skill.THIEVING, 17), 10)));
		Assert.assertEquals("Level 40 of 85", training.describe(step("Reach combat level 85"), levels(Map.of(), 40)));
	}

	@Test
	public void saysNothingItDoesNotKnow()
	{
		Assert.assertNull(Training.UNKNOWN.describe(step("Train Thieving to 21"), AccountState.EMPTY));
		Assert.assertNull(Training.UNKNOWN.describe(step("Cook's Assistant"), AccountState.EMPTY));
	}

	@Test
	public void everyLevelIsForALaterStep()
	{
		List<String> titles = guide.getSteps().stream().map(GuideStep::getTitle).collect(Collectors.toList());
		for (GuideStep step : guide.getSteps())
		{
			if (step.getKind() == GuideStep.Kind.TRAIN && step.getGoals().get(0).getType() == Goal.Type.SKILL)
			{
				Assert.assertTrue(step.getTitle(), titles.lastIndexOf(step.getNeededFor()) > titles.indexOf(step.getTitle()));
			}
		}
		Assert.assertEquals("Tribal Totem", step("Train Thieving to 21").getNeededFor());
	}
}
