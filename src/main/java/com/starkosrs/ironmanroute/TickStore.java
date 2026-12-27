package com.starkosrs.ironmanroute;

import com.google.common.base.Splitter;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import javax.annotation.Nullable;
import javax.inject.Inject;
import net.runelite.client.config.ConfigManager;

/**
 * Saves ticks in RuneLite's config, separately for each RuneScape account.
 */
class TickStore
{
	static final String KEY = "ticks";

	private final ConfigManager configManager;

	@Inject
	TickStore(ConfigManager configManager)
	{
		this.configManager = configManager;
	}

	/** The account ticks are saved for, or null before the first login. */
	@Nullable
	String getProfile()
	{
		return configManager.getRSProfileKey();
	}

	Set<String> load(@Nullable String profile)
	{
		String saved = profile == null ? null : configManager.getConfiguration(IronmanRouteConfig.GROUP, profile, KEY);
		return saved == null
			? Collections.emptySet()
			: new HashSet<>(Splitter.on(',').omitEmptyStrings().splitToList(saved));
	}

	void save(String profile, Set<String> ticks)
	{
		configManager.setConfiguration(IronmanRouteConfig.GROUP, profile, KEY, String.join(",", new TreeSet<>(ticks)));
	}
}
