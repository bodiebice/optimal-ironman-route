package com.starkosrs.ironmanroute.account;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import lombok.Value;
import net.runelite.api.Skill;

/**
 * A snapshot of what the game says the account has done.
 */
@Value
public class AccountState
{
	public static final AccountState EMPTY = new AccountState(
		Collections.emptySet(), Collections.emptySet(), Collections.emptyMap(), 0, Collections.emptySet());

	/** Includes the finished ones. */
	Set<String> startedQuests;
	Set<String> finishedQuests;
	Map<Skill, Integer> levels;
	int combatLevel;
	Set<Tracker> reachedTrackers;
}
