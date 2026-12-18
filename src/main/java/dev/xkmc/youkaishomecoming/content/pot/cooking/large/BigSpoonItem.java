package dev.xkmc.youkaishomecoming.content.pot.cooking.large;

import com.google.gson.JsonObject;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import io.github.fabricators_of_create.porting_lib.core.PortingLib;
import io.github.fabricators_of_create.porting_lib.data.ExistingFileHelper;
import io.github.fabricators_of_create.porting_lib.models.generators.CustomLoaderBuilder;
import io.github.fabricators_of_create.porting_lib.models.generators.ItemModelBuilder;
import io.github.fabricators_of_create.porting_lib.models.generators.ModelFile;
import dev.xkmc.youkaishomecoming.init.registrate.YHBlocks;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;

import java.util.LinkedHashMap;
import java.util.Map;

public class BigSpoonItem extends Item {

	public BigSpoonItem(Properties prop) {
		super(prop.attributes(ItemAttributeModifiers.builder()
				.add(Attributes.BLOCK_INTERACTION_RANGE,
						new AttributeModifier(YoukaisHomecoming.loc("big_spoon"), 2,
								AttributeModifier.Operation.ADD_VALUE),
						EquipmentSlotGroup.HAND)
				.build()));
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		var level = ctx.getLevel();
		var pos = ctx.getClickedPos();
		var state = level.getBlockState(pos);
		if (state.is(Blocks.CAULDRON)) {
			if (!level.isClientSide()) {
				level.setBlockAndUpdate(pos, YHBlocks.STOCKPOT.getDefaultState());
				ctx.getItemInHand().shrink(1);
			}
			return InteractionResult.SUCCESS;
		}
		if (state.is(Blocks.WATER_CAULDRON)) {
			if (!level.isClientSide()) {
				level.setBlockAndUpdate(pos, YHBlocks.LARGE_POT.getDefaultState());
				ctx.getItemInHand().shrink(1);
			}
			return InteractionResult.SUCCESS;
		}
		return super.useOn(ctx);
	}

	public static void buildModel(DataGenContext<Item, BigSpoonItem> ctx, RegistrateItemModelProvider pvd) {
		var loc = pvd.modLoc("item/" + ctx.getName());
		var itemModel = new ItemModelBuilder(loc, pvd.existingFileHelper)
				.parent(new ModelFile.UncheckedModelFile(pvd.mcLoc("item/generated")))
				.texture("layer0", pvd.modLoc("item/" + ctx.getName()));
		var blockModel = new ItemModelBuilder(loc, pvd.existingFileHelper)
				.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/big_spoon")))
				.texture("parts", pvd.modLoc("block/bowl/stock/stockpot_parts"))
				.texture("particle", pvd.modLoc("block/bowl/stock/stockpot_parts"))
				.renderType("cutout");
		pvd.getBuilder("item/" + ctx.getName())
				.guiLight(BlockModel.GuiLight.FRONT)
				.customLoader(SeparateTransforms::new)
				.base(blockModel)
				.perspective(ItemDisplayContext.GUI, itemModel);
	}

	/**
	 * Data generator for Porting-Lib's separate_transforms model loader.
	 */
	private static class SeparateTransforms extends CustomLoaderBuilder<ItemModelBuilder> {

		private ItemModelBuilder base;
		private final Map<ItemDisplayContext, ItemModelBuilder> perspectives = new LinkedHashMap<>();

		SeparateTransforms(ItemModelBuilder parent, ExistingFileHelper helper) {
			super(PortingLib.id("separate_transforms"), parent, helper, false);
		}

		SeparateTransforms base(ItemModelBuilder base) {
			this.base = base;
			return this;
		}

		SeparateTransforms perspective(ItemDisplayContext ctx, ItemModelBuilder model) {
			perspectives.put(ctx, model);
			return this;
		}

		@Override
		public JsonObject toJson(JsonObject json) {
			json = super.toJson(json);
			json.add("base", base.toJson());
			JsonObject persp = new JsonObject();
			perspectives.forEach((k, v) -> persp.add(k.getSerializedName(), v.toJson()));
			json.add("perspectives", persp);
			return json;
		}

	}

}
