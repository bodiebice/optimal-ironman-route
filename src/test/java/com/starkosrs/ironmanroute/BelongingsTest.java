package com.starkosrs.ironmanroute;

import com.starkosrs.ironmanroute.account.Belongings;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.runelite.api.gameval.ItemID;
import org.junit.Assert;
import org.junit.Test;

public class BelongingsTest
{
	@Test
	public void everyFormOfAnItemCounts()
	{
		Belongings belongings = new Belongings(
			Map.of(ItemID.CANDLE_LANTERN_LIT, 1), Map.of(ItemID.CANDLE_LANTERN_UNLIT, 2, ItemID.ROPE, 5));
		List<Integer> lantern = List.of(ItemID.CANDLE_LANTERN_UNLIT, ItemID.CANDLE_LANTERN_LIT);
		Assert.assertEquals(1, belongings.countCarried(lantern));
		Assert.assertEquals(2, belongings.countBanked(lantern));
		Assert.assertEquals(0, Belongings.UNKNOWN.countBanked(lantern));
	}

	@Test
	public void theBankSurvivesARestart()
	{
		Map<Integer, Integer> bank = Map.of(ItemID.ROPE, 2, ItemID.FEATHER, 12345);
		Assert.assertEquals(bank, BankStore.parse(BankStore.format(bank)));
		Assert.assertEquals("a bank without any of them is not an unknown bank", Map.of(), BankStore.parse(BankStore.format(Map.of())));
		Assert.assertFalse(BankStore.format(Map.of()).isEmpty());
	}

	@Test
	public void theGuideKnowsTheFormsThatMatter()
	{
		Map<String, List<Integer>> ids = GuideTest.load().getSteps().stream()
			.flatMap(step -> step.getItems().stream()).flatMap(line -> line.getKeep().stream())
			.collect(Collectors.toMap(item -> item.getName(), item -> item.getIds(), (a, b) -> a));
		Assert.assertTrue("the apron from the quest", ids.get("White apron").contains(ItemID.PIRATETREASURE_APRON));
		Assert.assertTrue("a polished bone", ids.get("Ram skull").contains(ItemID.RAG_POLISHED_RAM_BONE));
		Assert.assertTrue("a lit lantern", ids.get("Candle lantern").contains(ItemID.CANDLE_LANTERN_LIT));
		Assert.assertFalse("half a cake", ids.get("Chocolate cake").size() > 1);
	}
}
