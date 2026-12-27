package com.optimalironmanroute;

import com.optimalironmanroute.guide.Destination;
import com.optimalironmanroute.guide.Guide;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.PluginMessage;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

public class ShortestPathBridgeTest
{
	private final List<PluginMessage> sent = new ArrayList<>();
	private final List<Destination> gone = new ArrayList<>();
	private final List<Destination> next = new ArrayList<>();
	private ShortestPathBridge bridge;
	private Destination destination;

	@Before
	public void setUp()
	{
		EventBus eventBus = new EventBus();
		eventBus.register(PluginMessage.class, sent::add, 0);
		ClientThread clientThread = new ClientThread()
		{
			@Override
			public void invokeLater(Runnable runnable)
			{
				runnable.run();
			}
		};
		bridge = new ShortestPathBridge(null, eventBus, clientThread);
		Guide guide = GuideTest.load();
		destination = guide.getSteps().get(1).getTo();
	}

	private List<String> sentNames()
	{
		return sent.stream().map(PluginMessage::getName).collect(Collectors.toList());
	}

	private void answer(String id, Map<String, Object> rest)
	{
		Map<String, Object> data = new HashMap<>(rest);
		data.put("id", id);
		bridge.onMessage(new PluginMessage("shortestpath", "currentTarget", data), next::add, gone::add);
	}

	private static Map<String, Object> path(WorldPoint... targets)
	{
		return Map.of("set", true, "target", List.of(targets));
	}

	@Test
	public void asksForAPathWithoutTouchingSettings()
	{
		bridge.show(destination);
		Assert.assertEquals("shortestpath", sent.get(0).getNamespace());
		Assert.assertEquals("path", sent.get(0).getName());
		Assert.assertEquals(Map.of("target", destination.getPoint()), sent.get(0).getData());
	}

	@Test
	public void staysQuietWithoutAPath()
	{
		bridge.check();
		bridge.clear();
		Assert.assertEquals(List.of(), sentNames());
	}

	@Test
	public void removesItsOwnPath()
	{
		bridge.show(destination);
		bridge.check();
		answer("Optimal Ironman Route", path(destination.getPoint()));
		bridge.clear();
		bridge.clear();
		Assert.assertEquals(List.of("path", "getTarget", "clear"), sentNames());
		Assert.assertEquals(List.of(), gone);
	}

	@Test
	public void leavesAPathThatReplacedItAlone()
	{
		bridge.show(destination);
		answer("Optimal Ironman Route", path(new WorldPoint(3200, 3200, 0)));
		Assert.assertEquals("may be from before ours", List.of(), gone);
		answer("Optimal Ironman Route", path(new WorldPoint(3200, 3200, 0)));
		Assert.assertEquals(List.of(destination), gone);
		bridge.clear();
		Assert.assertEquals(List.of("path"), sentNames());
	}

	@Test
	public void noticesArrival()
	{
		bridge.show(destination);
		answer("Optimal Ironman Route", path(destination.getPoint()));
		answer("Optimal Ironman Route", Map.of("set", false));
		answer("Optimal Ironman Route", Map.of("set", false));
		Assert.assertEquals(List.of(destination), gone);
	}

	@Test
	public void ignoresAnswersToOthers()
	{
		bridge.show(destination);
		for (int i = 0; i < 5; i++)
		{
			answer("another plugin", Map.of("set", false));
			bridge.onMessage(new PluginMessage("shortestpath", "currentTarget"), next::add, gone::add);
		}
		Assert.assertEquals(List.of(), gone);
	}

	@Test
	public void goesOnOnlyWhenNoPathIsUp()
	{
		bridge.showIfFree(destination);
		Assert.assertEquals(List.of("getTarget"), sentNames());
		answer("Optimal Ironman Route next stop", path(new WorldPoint(3200, 3200, 0)));
		answer("Optimal Ironman Route next stop", Map.of("set", false));
		Assert.assertEquals("a late answer is not for us", List.of("getTarget"), sentNames());
		Assert.assertEquals(List.of(), next);

		bridge.showIfFree(destination);
		answer("Optimal Ironman Route next stop", Map.of("set", false));
		Assert.assertEquals(List.of("getTarget", "getTarget", "path"), sentNames());
		Assert.assertEquals(List.of(destination), next);
	}

	@Test
	public void stoppingCancelsGoingOn()
	{
		bridge.showIfFree(destination);
		bridge.clear();
		answer("Optimal Ironman Route next stop", Map.of("set", false));
		Assert.assertEquals(List.of("getTarget"), sentNames());
	}
}
