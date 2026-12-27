package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.account.AccountState;
import com.starkosrs.ironmanroute.guide.Goal;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.util.Collections;
import java.util.Map;
import javax.annotation.Nullable;
import lombok.Value;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import net.runelite.client.util.QuantityFormatter;

/**
 * How far the player is with the levels the guide asks for. Kept apart from the rest of the account, because
 * experience changes all the time while nothing else does.
 */
@Value
public class Training
{
	static final Training UNKNOWN = new Training(Collections.emptyMap());

	Map<Skill, Integer> experience;

	/** Experience in the skill a step trains, or null when that isn't known or the step trains no single skill. */
	@Nullable
	public Integer getExperience(GuideStep step)
	{
		Goal goal = getGoal(step);
		return goal == null || goal.getType() != Goal.Type.SKILL ? null : experience.get(Skill.valueOf(goal.getName()));
	}

	/** Experience at which a training step is done. */
	public static int getTarget(GuideStep step)
	{
		return Experience.getXpForLevel(step.getGoals().get(0).getLevel());
	}

	/** Such as "Level 17 of 21, 2,211 XP to go", or null when the step isn't training or the level isn't known. */
	@Nullable
	public String describe(GuideStep step, AccountState account)
	{
		Goal goal = getGoal(step);
		if (goal == null)
		{
			return null;
		}
		int level = goal.getType() == Goal.Type.COMBAT
			? account.getCombatLevel()
			: account.getLevels().getOrDefault(Skill.valueOf(goal.getName()), 0);
		if (level == 0)
		{
			return null;
		}
		Integer current = getExperience(step);
		return "Level " + level + " of " + goal.getLevel()
			+ (current == null ? "" : ", " + QuantityFormatter.formatNumber(Math.max(0, getTarget(step) - current)) + " XP to go");
	}

	@Nullable
	private static Goal getGoal(GuideStep step)
	{
		return step.getKind() == GuideStep.Kind.TRAIN ? step.getGoals().get(0) : null;
	}
}
