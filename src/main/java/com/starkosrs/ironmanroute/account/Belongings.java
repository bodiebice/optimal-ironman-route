package com.starkosrs.ironmanroute.account;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * How many the player has of each item the guide says to keep.
 */
@Value
public class Belongings
{
	public static final Belongings UNKNOWN = new Belongings(Collections.emptyMap(), null);

	/** In the inventory or worn, by item id. */
	Map<Integer, Integer> carried;
	/** In the bank when it was last open, by item id, or null when it never was. */
	@Nullable
	Map<Integer, Integer> banked;

	public int countCarried(List<Integer> ids)
	{
		return count(carried, ids);
	}

	public int countBanked(List<Integer> ids)
	{
		return banked == null ? 0 : count(banked, ids);
	}

	private static int count(Map<Integer, Integer> items, List<Integer> ids)
	{
		return ids.stream().mapToInt(id -> items.getOrDefault(id, 0)).sum();
	}
}
