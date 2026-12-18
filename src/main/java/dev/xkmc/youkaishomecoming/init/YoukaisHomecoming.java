package dev.xkmc.youkaishomecoming.init;

import com.mojang.logging.LogUtils;
import dev.xkmc.l2core.init.L2LibReg;
import dev.xkmc.l2core.init.reg.registrate.L2Registrate;
import dev.xkmc.l2core.init.reg.registrate.SimpleEntry;
import dev.xkmc.l2core.init.reg.simple.IngReg;
import dev.xkmc.l2core.init.reg.simple.IngVal;
import dev.xkmc.l2core.init.reg.simple.Reg;
import dev.xkmc.l2core.serial.config.ConfigTypeEntry;
import dev.xkmc.l2core.serial.config.PacketHandlerWithConfig;
import dev.xkmc.l2damagetracker.contents.attack.AttackEventHandler;
import dev.xkmc.l2serial.serialization.custom_handler.Handlers;
import dev.xkmc.youkaishomecoming.content.item.fluid.SlipBottleIngredient;
import dev.xkmc.youkaishomecoming.content.item.fluid.YHFluidHandler;
import dev.xkmc.youkaishomecoming.content.pot.basin.BasinBlockEntity;
import dev.xkmc.youkaishomecoming.content.pot.cooking.core.CookingBlockEntity;
import dev.xkmc.youkaishomecoming.content.pot.ferment.FermentationTankBlockEntity;
import dev.xkmc.youkaishomecoming.content.pot.kettle.KettleBlockEntity;
import dev.xkmc.youkaishomecoming.content.pot.rack.DryingRackBlockEntity;
import dev.xkmc.youkaishomecoming.content.pot.steamer.SteamerBlockEntity;
import dev.xkmc.youkaishomecoming.content.pot.table.food.YHSushi;
import dev.xkmc.youkaishomecoming.content.pot.table.item.ModelIngredientData;
import dev.xkmc.youkaishomecoming.content.pot.table.item.TableItemManager;
import dev.xkmc.youkaishomecoming.content.pot.tank.CopperTankBlockEntity;
import dev.xkmc.youkaishomecoming.content.trade.WanderingTraderTrades;
import dev.xkmc.youkaishomecoming.events.EffectEventHandlers;
import dev.xkmc.youkaishomecoming.events.GeneralEventHandlers;
import dev.xkmc.youkaishomecoming.events.YHAttackListener;
import dev.xkmc.youkaishomecoming.init.data.YHBiomeModifiers;
import dev.xkmc.youkaishomecoming.init.data.YHBiomes;
import dev.xkmc.youkaishomecoming.init.data.YHModConfig;
import dev.xkmc.youkaishomecoming.init.food.InitializationMarker;
import dev.xkmc.youkaishomecoming.init.loot.YHLootModifiers;
import dev.xkmc.youkaishomecoming.init.registrate.*;
import dev.xkmc.youkaishomecoming.mixin.ItemAccessor;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import org.slf4j.Logger;

/**
 * Fabric main entrypoint.
 * <p>
 * Initialization order matters on Fabric (there is no mod event bus):
 * <ol>
 * <li>library setup and content class initialization ({@link #registerContent()}); builders are only
 * declared here, simple registries ({@code Reg/SR/DCReg/IngReg}) register eagerly,</li>
 * <li>config initialization,</li>
 * <li>{@code REGISTRATE.register()}, flushing every Registrate entry into the vanilla registries,</li>
 * <li>everything that needs registered content: storages, events, worldgen, compat.</li>
 * </ol>
 * To expose a new hook of another class, add one call to the method of the matching concern below.
 */
public class YoukaisHomecoming implements ModInitializer {

	public static final String MODID = "youkaisfeasts";
	public static final Logger LOGGER = LogUtils.getLogger();
	public static final L2Registrate REGISTRATE = new YHRegistrate(MODID);
	public static final Reg REG = new Reg(MODID);

	public static final PacketHandlerWithConfig HANDLER = new PacketHandlerWithConfig(MODID, 2);

	public static final SimpleEntry<CreativeModeTab> TAB =
			REGISTRATE.buildModCreativeTab("block", "Youkais' Feasts - Utensil and Tools",
					e -> e.icon(YHBlocks.STEAMER_POT::asStack));

	public static final SimpleEntry<CreativeModeTab> CROP =
			REGISTRATE.buildModCreativeTab("crop", "Youkais' Feasts - Crops",
					e -> e.icon(YHItems.CAMELLIA::asStack));

	public static final SimpleEntry<CreativeModeTab> FOOD =
			REGISTRATE.buildModCreativeTab("food", "Youkais' Feasts - Food and Ingredients",
					e -> e.icon(YHSushi.LORELEI_NIGIRI.item::asStack));

	public static final SimpleEntry<CreativeModeTab> DECO =
			REGISTRATE.buildModCreativeTab("deco", "Youkais' Feasts - Furniture",
					e -> e.icon(YHBlocks.WoodType.OAK.seat::asStack));

	public static final ConfigTypeEntry<ModelIngredientData> INGREDIENT = new ConfigTypeEntry<>(HANDLER, "ingredient", ModelIngredientData.class);
	public static final ConfigTypeEntry<YHFluidHandler.Config> FLUID_MAP = new ConfigTypeEntry<>(HANDLER, "fluid_mapping", YHFluidHandler.Config.class);

	public static final IngVal<SlipBottleIngredient> ING_BOTTLE = IngReg.of(REG).reg("slip_bottle", SlipBottleIngredient.class);

	@Override
	public void onInitialize() {
		Handlers.enableVanilla(Fluid.class, BuiltInRegistries.FLUID);
		InitializationMarker.expectAndAdvance(0);
		registerLibraries();
		registerContent();
		registerConfig();
		// Fabric registers items before mob effects, but food properties need bound effect holders
		REGISTRATE.registerEarly(BuiltInRegistries.MOB_EFFECT);
		REGISTRATE.registerEarly(BuiltInRegistries.ENTITY_TYPE);
		REGISTRATE.register();
		registerStorages();
		registerEvents();
		registerWorldGen();
		registerCompat();
		registerMisc();
	}

	/**
	 * Library setup that must exist before any content class is touched.
	 */
	private static void registerLibraries() {
		L2LibReg.register();
		HANDLER.init();
		AttackEventHandler.register(3943, new YHAttackListener());
	}

	/**
	 * Content classes: declares every Registrate builder and registers vanilla-registry content eagerly.
	 */
	private static void registerContent() {
		YHBlocks.register();
		YHEffects.register();
		YHEntities.register();
		YHSounds.register();
		YHCriteriaTriggers.register();
		YHWorldGen.register();
		TableItemManager.init();
	}

	/**
	 * Configs; must be initialized before {@code REGISTRATE.register()}.
	 */
	private static void registerConfig() {
		YHModConfig.init();
	}

	/**
	 * Fabric Transfer storages; need the block entity types registered by Registrate.
	 */
	private static void registerStorages() {
		YHFluidHandler.registerStorages();
		CookingBlockEntity.register();
		KettleBlockEntity.register();
		CopperTankBlockEntity.register();
		SteamerBlockEntity.register();
		BasinBlockEntity.register();
		FermentationTankBlockEntity.register();
		DryingRackBlockEntity.register();
	}

	/**
	 * Server-side game events.
	 */
	private static void registerEvents() {
		YHLootModifiers.init();
		GeneralEventHandlers.init();
		EffectEventHandlers.init();
		WanderingTraderTrades.init();
	}

	/**
	 * World generation hooks.
	 */
	private static void registerWorldGen() {
		YHBiomes.register();
		YHBiomeModifiers.init();
	}

	/**
	 * Optional mod integrations.
	 */
	private static void registerCompat() {
		// TerraBlender registers itself through its "terrablender" entrypoint (compat.terrablender.Terrablender).
	}

	/**
	 * Remaining one-off vanilla tweaks.
	 */
	private static void registerMisc() {
		((ItemAccessor) Items.POTION).setCraftingRemainingItem(Items.GLASS_BOTTLE);
	}

	public static ResourceLocation loc(String id) {
		return ResourceLocation.fromNamespaceAndPath(MODID, id);
	}

}
