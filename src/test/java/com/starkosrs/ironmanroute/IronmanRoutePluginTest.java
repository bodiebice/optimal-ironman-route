package com.starkosrs.ironmanroute;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/**
 * Starts RuneLite with the plugin loaded: ./gradlew run
 */
public class IronmanRoutePluginTest
{
	@SuppressWarnings("unchecked")
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(IronmanRoutePlugin.class);
		RuneLite.main(args);
	}
}
