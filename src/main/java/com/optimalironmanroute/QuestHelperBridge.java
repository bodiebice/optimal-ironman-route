package com.optimalironmanroute;

import com.google.common.collect.ImmutableMap;
import javax.inject.Inject;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.PluginMessage;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;

/**
 * Hands a quest over to the Quest Helper plugin, using only what RuneLite offers plugins for this:
 * a {@link PluginMessage}, and opening a sidebar panel by its id. Only ever call it for a click.
 */
class QuestHelperBridge
{
	private static final String PLUGIN_NAME = "Quest Helper";
	private static final String PANEL_ID = "com.questhelper.panel.QuestHelperPanel";
	private static final String SOURCE = "Optimal Ironman Route";

	private final OtherPlugins otherPlugins;
	private final EventBus eventBus;
	private final ClientToolbar clientToolbar;

	@Inject
	QuestHelperBridge(OtherPlugins otherPlugins, EventBus eventBus, ClientToolbar clientToolbar)
	{
		this.otherPlugins = otherPlugins;
		this.eventBus = eventBus;
		this.clientToolbar = clientToolbar;
	}

	/**
	 * Must be called on the EDT.
	 *
	 * @param helper Quest Helper's own name for the quest or diary
	 * @return false when Quest Helper isn't installed or is turned off
	 */
	boolean open(String helper)
	{
		if (!otherPlugins.isEnabled(PLUGIN_NAME))
		{
			return false;
		}

		// Starts the helper once https://github.com/Zoinkwiz/quest-helper/pull/2756 is released.
		// Until then Quest Helper ignores this, and the player picks the quest in the panel.
		eventBus.post(new PluginMessage("questhelper", "start",
			ImmutableMap.of("quest", helper, "source", SOURCE)));
		clientToolbar.openPanel(NavigationButton.builder().id(PANEL_ID).build());
		return true;
	}
}
