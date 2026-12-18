package dev.xkmc.youkaishomecoming.init.loot;

import dev.xkmc.l2core.init.reg.simple.SR;
import dev.xkmc.l2core.init.reg.simple.Val;
import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.init.data.TagRef;
import dev.xkmc.youkaishomecoming.init.data.YHBiomeTagsProvider;
import dev.xkmc.youkaishomecoming.init.food.YHFood;
import dev.xkmc.youkaishomecoming.init.registrate.YHEntities;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.advancements.critereon.EntityEquipmentPredicate;
import net.minecraft.advancements.critereon.EntityFlagsPredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.EntityTypePredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

/**
 * Fabric replacement of the NeoForge global loot modifiers this mod shipped
 * (data/youkaisfeasts/loot_modifiers + data/neoforge/loot_modifiers/global_loot_modifiers.json).
 * Each modifier is applied to the matching loot tables through {@link LootTableEvents#MODIFY},
 * in the order of the original global modifier list.
 */
public class YHLootModifiers {

	public static final Val<LootItemConditionType> BIOME_CHECK = SR.of(YoukaisHomecoming.REG, Registries.LOOT_CONDITION_TYPE)
			.reg("biome_check", () -> new LootItemConditionType(BiomeTagCondition.CODEC));

	public static final Val<LootItemFunctionType<ReplaceItemFunction>> REPLACE_ITEM = SR.of(YoukaisHomecoming.REG, Registries.LOOT_FUNCTION_TYPE)
			.reg("replace_item", () -> new LootItemFunctionType<>(ReplaceItemFunction.CODEC));

	private static final float FISHING_REPLACE_CHANCE = 0.1f;

	public static void init() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> modify(key, table, registries));
	}

	private static void modify(ResourceKey<LootTable> key, LootTable.Builder table, HolderLookup.Provider registries) {
		// tuna_hunt: entities killed by a tuna drop nothing
		if (key.location().getPath().startsWith("entities/")) {
			table.apply(SetItemCountFunction.setCount(ConstantValue.exactly(0))
					.when(killer(YHEntities.TUNA.get())));
		}
		// scavenging_roe: salmon killed with a knife while not on fire may drop roe
		if (key.equals(EntityType.SALMON.getDefaultLootTable())) {
			table.withPool(LootPool.lootPool()
					.add(LootItem.lootTableItem(YHFood.ROE.item.get()))
					.when(killedByKnife())
					.when(fire(false))
					.when(LootItemRandomChanceCondition.randomChance(0.5f)));
		}
		// fishing_lamprey, fishing_crab: replace the catch in specific biomes
		if (key.equals(BuiltInLootTables.FISHING)) {
			var biomes = registries.lookupOrThrow(Registries.BIOME);
			table.apply(ReplaceItemFunction.replace(YHFood.RAW_LAMPREY.item.asStack())
					.when(LootItemRandomChanceCondition.randomChance(FISHING_REPLACE_CHANCE))
					.when(biome(biomes, YHBiomeTagsProvider.LAMPREY)));
			table.apply(ReplaceItemFunction.replace(YHFood.CRAB.item.asStack())
					.when(LootItemRandomChanceCondition.randomChance(FISHING_REPLACE_CHANCE))
					.when(biome(biomes, YHBiomeTagsProvider.CRAB_FISHING)));
		}
		// udumbara_ancient_city_loot, udumbara_ancient_city_ice_box_loot
		if (key.equals(BuiltInLootTables.ANCIENT_CITY) || key.equals(BuiltInLootTables.ANCIENT_CITY_ICE_BOX)) {
			table.withPool(LootPool.lootPool().add(NestedLootTable.lootTableReference(YHLootGen.UDUMBARA_LOOT)));
		}
	}

	private static LootItemCondition.Builder biome(HolderLookup.RegistryLookup<Biome> biomes, TagKey<Biome> tag) {
		var set = biomes.getOrThrow(tag);
		return () -> new BiomeTagCondition(set);
	}

	private static LootItemCondition.Builder killer(EntityType<?> type) {
		return LootItemEntityPropertyCondition.hasProperties(
				LootContext.EntityTarget.ATTACKER,
				EntityPredicate.Builder.entity().entityType(EntityTypePredicate.of(type)));
	}

	public static LootItemCondition.Builder killedByKnife() {
		return LootItemEntityPropertyCondition.hasProperties(
				LootContext.EntityTarget.ATTACKER,
				EntityPredicate.Builder.entity().equipment(
						EntityEquipmentPredicate.Builder.equipment().mainhand(
										ItemPredicate.Builder.item().of(TagRef.TOOLS_KNIFE))
								.build()));
	}

	private static LootItemCondition.Builder fire(boolean fire) {
		return LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
				EntityPredicate.Builder.entity().flags(
						EntityFlagsPredicate.Builder.flags().setOnFire(fire)));
	}

}
