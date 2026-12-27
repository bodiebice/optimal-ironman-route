package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.account.ItemReader;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.widgets.Widget;
import org.junit.Assert;
import org.junit.Test;

public class ItemReaderTest
{
	private static final Set<Integer> KEEP = Set.of(ItemID.ROPE, ItemID.GARLIC);

	private Item[] bank;
	private boolean open;

	private final Widget window = fake(Widget.class, null);
	private final ItemContainer container = fake(ItemContainer.class, "getItems");
	private final Client client = fake(Client.class, null);

	@SuppressWarnings("unchecked")
	private <T> T fake(Class<T> type, String items)
	{
		return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, args) ->
		{
			if (method.getName().equals(items))
			{
				return bank;
			}
			if (method.getName().equals("getItemContainer") && args[0].equals(InventoryID.BANK))
			{
				return bank == null ? null : container;
			}
			if (method.getName().equals("getWidget") && args[0].equals(InterfaceID.Bankmain.UNIVERSE))
			{
				return open ? window : null;
			}
			throw new AssertionError(method);
		});
	}

	@Test
	public void countsOnlyTheItemsToKeep()
	{
		open = true;
		// The last two are a placeholder and an empty slot.
		bank = new Item[]{new Item(ItemID.ROPE, 2), new Item(ItemID.COINS, 5000), new Item(ItemID.ROPE, 1),
			new Item(ItemID.Placeholder.GARLIC, 1), new Item(-1, 0)};
		Assert.assertEquals(Map.of(ItemID.ROPE, 3), new ItemReader(client, null).readBank(KEEP));
	}

	@Test
	public void aClosedBankIsNotAnEmptyOne()
	{
		Assert.assertNull("never opened", new ItemReader(client, null).readBank(KEEP));
		bank = new Item[0];
		Assert.assertNull("just closed", new ItemReader(client, null).readBank(KEEP));
	}
}
