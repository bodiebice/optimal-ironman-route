package com.starkosrs.ironmanroute;

import javax.inject.Inject;
import net.runelite.client.plugins.PluginManager;

class OtherPlugins
{
	private final PluginManager pluginManager;

	@Inject
	OtherPlugins(PluginManager pluginManager)
	{
		this.pluginManager = pluginManager;
	}

	/** Whether a plugin is installed and turned on, by the name players see. */
	boolean isEnabled(String name)
	{
		return pluginManager.getPlugins().stream()
			.anyMatch(plugin -> name.equals(plugin.getName()) && pluginManager.isPluginEnabled(plugin));
	}
}
