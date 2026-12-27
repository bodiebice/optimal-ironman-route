package com.starkosrs.ironmanroute;

import com.google.inject.Guice;
import com.starkosrs.ironmanroute.account.AccountState;
import com.starkosrs.ironmanroute.guide.Guide;
import com.starkosrs.ironmanroute.guide.GuideItem;
import com.starkosrs.ironmanroute.guide.GuideStep;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.PluginMessage;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Puts directions together the way RuneLite does, by injection, with a stand-in for Shortest Path. The plugin
 * hears its answers and {@link Navigator} asks for paths, so this only works when they share one bridge.
 */
public class DirectionsWiringTest
{
	/** The part of the plugin that directions need. */
	private static class Parts
	{
		@Inject
		private ShortestPathBridge shortestPath;
		@Inject
		private Navigator navigator;
	}

	private final Guide guide = GuideTest.load();
	private final GuideStep ropes = guide.getSteps().get(0);
	private final GuideItem spade = item("Buy a spade");
	private final EventBus eventBus = new EventBus();
	private final Parts parts = new Parts();

	/** Where Shortest Path leads, or null when no path is up. */
	private WorldPoint path;

	private GuideItem item(String text)
	{
		return ropes.getItems().stream().filter(i -> i.getText().startsWith(text)).findFirst().orElseThrow(AssertionError::new);
	}

	@Before
	public void setUp()
	{
		ClientThread clientThread = new ClientThread()
		{
			@Override
			public void invokeLater(Runnable runnable)
			{
				runnable.run();
			}
		};
		// Providers, because Guice would otherwise try to fill in what these need from a running client.
		Guice.createInjector(binder ->
		{
			binder.bind(EventBus.class).toProvider(() -> eventBus);
			binder.bind(ClientThread.class).toProvider(() -> clientThread);
			binder.bind(OtherPlugins.class).toProvider(() -> new OtherPlugins(null));
		}).injectMembers(parts);

		eventBus.register(PluginMessage.class, this::answerAsShortestPath, 0);
		eventBus.register(PluginMessage.class, message -> parts.shortestPath.onMessage(message,
			parts.navigator::onShown, gone -> parts.navigator.onGone(gone, true)), 0);
	}

	private void answerAsShortestPath(PluginMessage message)
	{
		switch (message.getName())
		{
			case "path":
				path = (WorldPoint) message.getData().get("target");
				break;
			case "clear":
				path = null;
				break;
			case "getTarget":
				Map<String, Object> answer = new HashMap<>();
				answer.put("id", message.getData().get("id"));
				answer.put("set", path != null);
				if (path != null)
				{
					answer.put("target", List.of(path));
				}
				eventBus.post(new PluginMessage("shortestpath", "currentTarget", answer));
		}
	}

	private void passTicks()
	{
		for (int i = 0; i < 3; i++)
		{
			parts.shortestPath.check();
		}
	}

	private void tickSpade()
	{
		RouteProgress progress = new RouteProgress(guide, Set.of(spade.getId()), AccountState.EMPTY);
		parts.navigator.update(progress);
		parts.navigator.advance(progress, ropes, spade);
	}

	@Test
	public void directionsEndOnArrivalAndContinueAfterTicking()
	{
		parts.navigator.start(spade.getTo());
		passTicks();
		Assert.assertEquals(spade.getTo().getPoint(), path);
		Assert.assertSame(spade.getTo(), parts.navigator.getDestination());

		path = null;
		passTicks();
		Assert.assertNull("arrived", parts.navigator.getDestination());

		tickSpade();
		Assert.assertEquals("The Sheared Ram", parts.navigator.getDestination().getName());
		Assert.assertEquals(parts.navigator.getDestination().getPoint(), path);
	}

	@Test
	public void aPathThatReplacedOursSurvivesTicking()
	{
		WorldPoint someoneElses = new WorldPoint(3200, 3200, 0);
		parts.navigator.start(spade.getTo());
		passTicks();
		path = someoneElses;
		passTicks();
		tickSpade();
		Assert.assertEquals(someoneElses, path);
	}
}
