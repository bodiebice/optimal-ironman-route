package com.starkosrs.ironmanroute;

import com.google.common.base.Splitter;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import javax.inject.Inject;
import net.runelite.client.config.ConfigManager;

/**
 * Remembers how many of the items to keep were in the bank, separately for each RuneScape account, because the
 * game only tells while the bank is open.
 */
class BankStore
{
	static final String KEY = "bank";

	private final ConfigManager configManager;

	@Inject
	BankStore(ConfigManager configManager)
	{
		this.configManager = configManager;
	}

	/** Counts by item id, or null when the bank was never open. */
	@Nullable
	Map<Integer, Integer> load(@Nullable String profile)
	{
		String saved = profile == null ? null : configManager.getConfiguration(IronmanRouteConfig.GROUP, profile, KEY);
		return saved == null ? null : parse(saved);
	}

	void save(String profile, Map<Integer, Integer> bank)
	{
		configManager.setConfiguration(IronmanRouteConfig.GROUP, profile, KEY, format(bank));
	}

	/** Such as "954x2 1511x17", or "-" for none, which RuneLite would otherwise not save. */
	static String format(Map<Integer, Integer> bank)
	{
		return bank.isEmpty() ? "-" : new TreeMap<>(bank).entrySet().stream()
			.map(entry -> entry.getKey() + "x" + entry.getValue())
			.collect(Collectors.joining(" "));
	}

	static Map<Integer, Integer> parse(String saved)
	{
		Map<Integer, Integer> bank = new HashMap<>();
		for (String entry : Splitter.on(' ').split(saved))
		{
			int separator = entry.indexOf('x');
			if (separator > 0)
			{
				bank.put(Integer.parseInt(entry.substring(0, separator)), Integer.parseInt(entry.substring(separator + 1)));
			}
		}
		return bank;
	}
}
