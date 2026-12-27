package com.starkosrs.ironmanroute.account;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.game.ItemManager;

/**
 * Counts items the player has. Must be used on the client thread.
 */
public class ItemReader
{
	private final Client client;
	private final ItemManager itemManager;

	@Inject
	public ItemReader(Client client, ItemManager itemManager)
	{
		this.client = client;
		this.itemManager = itemManager;
	}

	/**
	 * What is in the inventory or worn.
	 *
	 * @param ids the items worth counting
	 */
	public Map<Integer, Integer> readCarried(Set<Integer> ids)
	{
		Map<Integer, Integer> counts = new HashMap<>();
		for (int container : new int[]{InventoryID.INV, InventoryID.WORN})
		{
			ItemContainer items = client.getItemContainer(container);
			if (items == null)
			{
				continue;
			}
			for (Item item : items.getItems())
			{
				// Banknotes have an id of their own.
				add(counts, ids, item.getId() < 0 ? -1 : itemManager.canonicalize(item.getId()), item.getQuantity());
			}
		}
		return counts;
	}

	/**
	 * What is in the bank, or null when it isn't open: the game empties its copy when the bank closes.
	 *
	 * @param ids the items worth counting
	 */
	@Nullable
	public Map<Integer, Integer> readBank(Set<Integer> ids)
	{
		ItemContainer bank = client.getItemContainer(InventoryID.BANK);
		if (bank == null || client.getWidget(InterfaceID.Bankmain.UNIVERSE) == null)
		{
			return null;
		}
		Map<Integer, Integer> counts = new HashMap<>();
		for (Item item : bank.getItems())
		{
			// Placeholders have an id of their own too, so they aren't counted.
			add(counts, ids, item.getId(), item.getQuantity());
		}
		return counts;
	}

	private static void add(Map<Integer, Integer> counts, Set<Integer> ids, int id, int quantity)
	{
		if (quantity > 0 && ids.contains(id))
		{
			counts.merge(id, quantity, Integer::sum);
		}
	}
}
