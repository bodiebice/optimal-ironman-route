package com.starkosrs.ironmanroute.account;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;

public class AccountReader
{
	private final Client client;

	@Inject
	public AccountReader(Client client)
	{
		this.client = client;
	}

	/** Must be called on the client thread. */
	public Map<Skill, Integer> readExperience()
	{
		Map<Skill, Integer> experience = new EnumMap<>(Skill.class);
		for (Skill skill : Skill.values())
		{
			experience.put(skill, client.getSkillExperience(skill));
		}
		return experience;
	}

	/**
	 * Must be called on the client thread, outside of any script.
	 *
	 * @param questNames the quests worth checking
	 * @param previous   the last snapshot of the same account; a finished quest stays finished, so
	 *                   those aren't looked up again
	 */
	public AccountState read(Set<String> questNames, AccountState previous)
	{
		Set<String> started = new HashSet<>();
		Set<String> finished = new HashSet<>();
		for (Quest quest : Quest.values())
		{
			String name = quest.getName();
			if (!questNames.contains(name))
			{
				continue;
			}
			QuestState state = previous.getFinishedQuests().contains(name) ? QuestState.FINISHED : quest.getState(client);
			if (state != QuestState.NOT_STARTED)
			{
				started.add(name);
			}
			if (state == QuestState.FINISHED)
			{
				finished.add(name);
			}
		}

		Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
		for (Skill skill : Skill.values())
		{
			levels.put(skill, client.getRealSkillLevel(skill));
		}

		Set<Tracker> reached = EnumSet.noneOf(Tracker.class);
		for (Tracker tracker : Tracker.values())
		{
			if (client.getVarbitValue(tracker.getVarbit()) >= tracker.getReachedAt())
			{
				reached.add(tracker);
			}
		}

		Player player = client.getLocalPlayer();
		return new AccountState(started, finished, levels, player == null ? 0 : player.getCombatLevel(), reached);
	}
}
