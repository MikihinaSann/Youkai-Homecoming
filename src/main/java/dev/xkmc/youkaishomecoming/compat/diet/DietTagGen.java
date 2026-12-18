package dev.xkmc.youkaishomecoming.compat.diet;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.Locale;

public enum DietTagGen {
	FRUITS, GRAINS, PROTEINS, SUGARS, VEGETABLES;

	public final TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("diet", name().toLowerCase(Locale.ROOT)));

}
