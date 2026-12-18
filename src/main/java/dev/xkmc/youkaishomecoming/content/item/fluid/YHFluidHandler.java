package dev.xkmc.youkaishomecoming.content.item.fluid;

import dev.xkmc.l2core.serial.config.BaseConfig;
import dev.xkmc.l2core.serial.config.CollectType;
import dev.xkmc.l2core.serial.config.ConfigCollect;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import dev.xkmc.youkaishomecoming.compat.create.CreateFluidHandler;
import dev.xkmc.youkaishomecoming.content.item.food.DynamicFoodItem;
import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.util.FluidUnits;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import io.github.fabricators_of_create.porting_lib.tags.Tags;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.item.MilkBottleItem;
import vectorwing.farmersdelight.common.registry.ModItems;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class YHFluidHandler {

	/**
	 * Exposes the drink items, their empty containers and the flasks to the Fabric Transfer API.
	 * Must be called once every item has been registered.
	 */
	public static void registerStorages() {
		FluidStorage.combinedItemApiProvider(Items.GLASS_BOTTLE).register(SakeFluidWrapper::storage);
		FluidStorage.combinedItemApiProvider(Items.BOWL).register(SakeFluidWrapper::storage);
		FluidStorage.ITEM.registerForItems((stack, ctx) -> SakeFluidWrapper.storage(ctx), SakeFluidWrapper.LIST.toArray(Item[]::new));
		FluidStorage.ITEM.registerForItems((stack, ctx) -> SlipFluidWrapper.storage(ctx), SlipFluidWrapper.LIST.toArray(Item[]::new));
	}

	@Nullable
	public static Object of(FluidStack stack) {
		var fluid = stack.getFluid();
		if (fluid instanceof YHFluid f) {
			return f.type;
		}
		var ans = YoukaisHomecoming.FLUID_MAP.getMerged().simpleFluidItems.get(stack.getFluid());
		if (ans != null) return ans;
		if (fluid.is(Tags.Fluids.MILK)) {
			return new Milk(ModItems.MILK_BOTTLE.get().getDefaultInstance(), -1);
		}
		if (FabricLoader.getInstance().isModLoaded("create")) {
			return CreateFluidHandler.of(stack);
		}
		return null;
	}

	public static class BottleFluid implements IYHFluidItem {

		protected final ItemStack stack;
		private final int color;

		public BottleFluid(ItemStack stack, int color) {
			this.stack = stack;
			this.color = color;
		}

		@Override
		public int getColor() {
			return color;
		}

		@Override
		public Item getContainer() {
			return Items.GLASS_BOTTLE;
		}

		@Override
		public ItemStack asStack(int count) {
			return stack.copyWithCount(count);
		}

	}

	public static class BucketFluid implements IYHFluidItem {
		private final ItemStack stack;
		private final int color;

		public BucketFluid(ItemStack stack, int color) {
			this.stack = stack;
			this.color = color;
		}

		@Override
		public int getColor() {
			return color;
		}

		@Override
		public int count() {
			return 1;
		}

		@Override
		public long amount() {
			return FluidUnits.BUCKET;
		}

		@Override
		public Item getContainer() {
			return Items.BUCKET;
		}

		@Override
		public ItemStack asStack(int count) {
			return stack.copyWithCount(count);
		}

	}

	public static class Milk extends BottleFluid implements IFluidPostEffect {

		public Milk(ItemStack stack, int color) {
			super(stack, color);
		}

		@Override
		public void onConsumeSlip(LivingEntity user) {
			((MilkBottleItem) ModItems.MILK_BOTTLE.get()).affectConsumer(
					ModItems.MILK_BOTTLE.get().getDefaultInstance(),
					user.level(), user);
		}

		@Override
		public @Nullable FoodProperties buildFoodProperties() {
			return new FoodProperties.Builder().alwaysEdible().build();
		}

		@Override
		public void appendHoverText(List<Component> list) {
			list.add(Component.translatable("farmersdelight.tooltip.milk_bottle").withStyle(ChatFormatting.BLUE));
		}

	}

	@SerialClass
	public static class Config extends BaseConfig {

		@SerialField
		@ConfigCollect(CollectType.MAP_OVERWRITE)
		public final LinkedHashMap<Fluid, FluidItem> simpleFluidItems = new LinkedHashMap<>();

		public Map<Item, Fluid> reverseMap = new LinkedHashMap<>();

		public void postMerge() {
			for (var e : simpleFluidItems.entrySet()) {
				reverseMap.put(e.getValue().item(), e.getKey());
			}
		}

		/**
		 * @param amount fluid amount of one item, in droplets
		 */
		public record FluidItem(
				Item item, long amount, int color
		) implements IYHFluidItem, IFluidPostEffect {

			@Override
			public int getColor() {
				return color;
			}

			@Override
			public Item getContainer() {
				return item.getRecipeRemainder(item.getDefaultInstance()).getItem();
			}

			@Override
			public ItemStack asStack(int count) {
				return new ItemStack(item, count);
			}

			@Override
			public void onConsumeSlip(LivingEntity user) {

			}

			@Override
			public @Nullable FoodProperties buildFoodProperties() {
				return DynamicFoodItem.get(item.getDefaultInstance(), null);
			}

			@Override
			public int count() {
				return (int) (FluidUnits.BUCKET / amount);
			}

		}

	}

}
