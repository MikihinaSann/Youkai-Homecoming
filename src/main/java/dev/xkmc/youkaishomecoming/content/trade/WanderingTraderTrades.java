package dev.xkmc.youkaishomecoming.content.trade;

import dev.xkmc.youkaishomecoming.init.food.YHCrops;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

public class WanderingTraderTrades {

	private static final int MAX_USES = 4;
	private static final int VILLAGER_XP = 1;
	private static final float PRICE_MULTIPLIER = 0.05F;

	/**
	 * Adds the seed trades to the generic (level 1) wandering trader pool.
	 */
	public static void init() {
		TradeOfferHelper.registerWanderingTraderOffers(1, trades -> {
			for (var crop : YHCrops.values()) {
				trades.add(seedTrade(crop));
			}
		});
	}

	private static VillagerTrades.ItemListing seedTrade(YHCrops crop) {
		int cost = emeraldCost(crop);
		return (trader, random) -> new MerchantOffer(new ItemCost(Items.EMERALD, cost),
				new ItemStack(crop.getSeed()), MAX_USES, VILLAGER_XP, PRICE_MULTIPLIER);
	}

	private static int emeraldCost(YHCrops crop) {
		return switch (crop) {
			case SOYBEAN, REDBEAN -> 1;
			case CUCUMBER, TEA -> 2;
			case RED_GRAPE, WHITE_GRAPE, BLACK_GRAPE -> 3;
			case UDUMBARA -> 16;
		};
	}

}
