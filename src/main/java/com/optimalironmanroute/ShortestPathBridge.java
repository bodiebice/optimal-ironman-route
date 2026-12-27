package com.optimalironmanroute;

import com.google.common.collect.ImmutableMap;
import com.optimalironmanroute.guide.Destination;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.PluginMessage;

/**
 * Asks the Shortest Path plugin to show the way somewhere, through the messages it documents for other
 * plugins: https://github.com/Skretzo/shortest-path/blob/master/docs/Cross-plugin-communication.md
 *
 * <p>There is one path for everyone. The player or another plugin can replace ours, and it ends on
 * arrival, so while ours is up this keeps asking what is shown, and never clears a path that isn't ours.
 *
 * <p>A singleton, because it remembers which path is ours: the plugin passes on the answers to what
 * {@link Navigator} asked for.
 */
@Singleton
class ShortestPathBridge
{
	private static final String PLUGIN_NAME = "Shortest Path";
	private static final String NAMESPACE = "shortestpath";
	private static final String SOURCE = "Optimal Ironman Route";
	private static final String FREE_CHECK = "Optimal Ironman Route next stop";
	/** One answer can still describe the path from before ours. */
	private static final int MISSES_BEFORE_GONE = 2;

	private final OtherPlugins otherPlugins;
	private final EventBus eventBus;
	private final ClientThread clientThread;

	// Client thread only.
	@Nullable
	private Destination shown;
	private int misses;
	/** What to show if the answer is that no path is up. */
	@Nullable
	private Destination waiting;

	@Inject
	ShortestPathBridge(OtherPlugins otherPlugins, EventBus eventBus, ClientThread clientThread)
	{
		this.otherPlugins = otherPlugins;
		this.eventBus = eventBus;
		this.clientThread = clientThread;
	}

	boolean isAvailable()
	{
		return otherPlugins.isEnabled(PLUGIN_NAME);
	}

	/** Shows the way from the player to a destination, in place of any other path. */
	void show(Destination destination)
	{
		clientThread.invokeLater(() ->
		{
			waiting = null;
			display(destination);
		});
	}

	/** Shows the way to a destination, unless someone else's path is up. {@link #onMessage} says when it is shown. */
	void showIfFree(Destination destination)
	{
		clientThread.invokeLater(() ->
		{
			waiting = destination;
			post("getTarget", ImmutableMap.of("id", FREE_CHECK));
		});
	}

	/** Removes our path, if it is still there. */
	void clear()
	{
		clientThread.invokeLater(() ->
		{
			waiting = null;
			if (shown != null)
			{
				shown = null;
				post("clear", Collections.emptyMap());
			}
		});
	}

	/** Call every game tick. */
	void check()
	{
		if (shown != null)
		{
			post("getTarget", ImmutableMap.of("id", SOURCE));
		}
	}

	/**
	 * Call for every plugin message, on the client thread.
	 *
	 * @param onShown told which destination from {@link #showIfFree} is now shown
	 * @param onGone told which destination's path is no longer shown
	 */
	void onMessage(PluginMessage message, Consumer<Destination> onShown, Consumer<Destination> onGone)
	{
		if (!NAMESPACE.equals(message.getNamespace()) || !"currentTarget".equals(message.getName()))
		{
			return;
		}
		Map<String, Object> data = message.getData();
		if (data == null)
		{
			return;
		}
		if (FREE_CHECK.equals(data.get("id")))
		{
			Destination next = waiting;
			waiting = null;
			if (next != null && Boolean.FALSE.equals(data.get("set")))
			{
				display(next);
				onShown.accept(next);
			}
			return;
		}
		if (shown == null || !SOURCE.equals(data.get("id")))
		{
			return;
		}

		Object targets = data.get("target");
		if (targets instanceof Collection && ((Collection<?>) targets).contains(shown.getPoint()))
		{
			misses = 0;
		}
		else if (++misses >= MISSES_BEFORE_GONE)
		{
			Destination gone = shown;
			shown = null;
			onGone.accept(gone);
		}
	}

	private void display(Destination destination)
	{
		shown = destination;
		misses = 0;
		post("path", ImmutableMap.of("target", destination.getPoint()));
	}

	private void post(String name, Map<String, Object> data)
	{
		eventBus.post(new PluginMessage(NAMESPACE, name, data));
	}
}
