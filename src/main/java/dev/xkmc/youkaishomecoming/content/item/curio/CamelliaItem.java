package dev.xkmc.youkaishomecoming.content.item.curio;

import com.google.gson.JsonObject;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import dev.xkmc.youkaishomecoming.init.data.YHLangData;
import io.github.fabricators_of_create.porting_lib.data.ExistingFileHelper;
import io.github.fabricators_of_create.porting_lib.models.generators.CustomLoaderBuilder;
import io.github.fabricators_of_create.porting_lib.models.generators.ItemModelBuilder;
import io.github.fabricators_of_create.porting_lib.models.generators.ModelFile;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Worn on the head: either in the vanilla helmet slot, or in the Trinkets head slot
 * (through the trinkets:head/hat item tag) when Trinkets is installed.
 */
public class CamelliaItem extends Item {

	public CamelliaItem(Properties properties) {
		super(properties.equipmentSlot((entity, stack) -> EquipmentSlot.HEAD));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext level, List<Component> list, TooltipFlag flag) {
		list.add(YHLangData.CAMELLIA.get());
	}

	public static void buildModel(DataGenContext<Item, CamelliaItem> ctx, RegistrateItemModelProvider pvd) {
		var itemModel = new ItemModelBuilder(null, pvd.existingFileHelper)
				.parent(new ModelFile.UncheckedModelFile(pvd.mcLoc("item/generated")))
				.texture("layer0", pvd.modLoc("item/crops/" + ctx.getName()));
		var blockModel = new ItemModelBuilder(null, pvd.existingFileHelper)
				.parent(new ModelFile.UncheckedModelFile(pvd.mcLoc("block/air")));
		pvd.getBuilder("item/" + ctx.getName())
				.guiLight(BlockModel.GuiLight.FRONT)
				.customLoader((parent, helper) -> new SeparateTransformsBuilder(parent, helper, itemModel))
				.perspective(ItemDisplayContext.HEAD, blockModel);
	}

	/**
	 * Model JSON for Porting-Lib's separate_transforms geometry loader: a base model, replaced by
	 * another model for some display contexts.
	 */
	private static class SeparateTransformsBuilder extends CustomLoaderBuilder<ItemModelBuilder> {

		private static final ResourceLocation LOADER = ResourceLocation.fromNamespaceAndPath("porting_lib", "separate_transforms");

		private final ItemModelBuilder base;
		private final Map<ItemDisplayContext, ItemModelBuilder> perspectives = new LinkedHashMap<>();

		private SeparateTransformsBuilder(ItemModelBuilder parent, ExistingFileHelper helper, ItemModelBuilder base) {
			super(LOADER, parent, helper, false);
			this.base = base;
		}

		private SeparateTransformsBuilder perspective(ItemDisplayContext context, ItemModelBuilder model) {
			perspectives.put(context, model);
			return this;
		}

		@Override
		public JsonObject toJson(JsonObject json) {
			json = super.toJson(json);
			json.add("base", base.toJson());
			JsonObject parts = new JsonObject();
			for (var e : perspectives.entrySet()) {
				parts.add(e.getKey().getSerializedName(), e.getValue().toJson());
			}
			json.add("perspectives", parts);
			return json;
		}

	}

}
