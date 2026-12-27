package com.starkosrs.ironmanroute.guide;

import com.starkosrs.ironmanroute.account.AccountState;
import com.starkosrs.ironmanroute.account.Tracker;
import lombok.Getter;
import net.runelite.api.Skill;

/**
 * Something the game itself can confirm, so the player doesn't have to tick it off.
 */
@Getter
public class Goal
{
	public enum Type
	{
		QUEST,
		QUEST_STARTED,
		SKILL,
		COMBAT,
		TRACKER
	}

	private Type type;
	/** Quest name, {@link Skill} constant or {@link Tracker} constant, depending on the type. */
	private String name;
	private int level;

	public boolean isMet(AccountState account)
	{
		switch (type)
		{
			case QUEST:
				return account.getFinishedQuests().contains(name);
			case QUEST_STARTED:
				return account.getStartedQuests().contains(name);
			case SKILL:
				return account.getLevels().getOrDefault(Skill.valueOf(name), 1) >= level;
			case COMBAT:
				return account.getCombatLevel() >= level;
			case TRACKER:
				return account.getReachedTrackers().contains(Tracker.valueOf(name));
			default:
				return false;
		}
	}
}
