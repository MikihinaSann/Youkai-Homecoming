package dev.xkmc.youkaishomecoming.compat.sereneseasons;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.Locale;

public enum Seasons {
	SPRING, SUMMER, AUTUMN, WINTER;

	/**
	 * Serene Seasons (Fabric) reads these tags; it is a data-only integration, no Serene Seasons classes are needed.
	 */
	private static final String MOD_ID = "sereneseasons";

	public final TagKey<Item> item;
	public final TagKey<Block> block;

	Seasons() {
		String name = name().toLowerCase(Locale.ROOT);
		item = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(MOD_ID, name + "_crops"));
		block = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MOD_ID, name + "_crops"));
	}

}
