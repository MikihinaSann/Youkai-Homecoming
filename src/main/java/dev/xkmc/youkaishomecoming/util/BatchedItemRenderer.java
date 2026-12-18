package dev.xkmc.youkaishomecoming.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.MatrixUtil;
import io.github.fabricators_of_create.porting_lib.models.TransformTypeDependentItemBakedModel;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Renders one item stack several times, each copy with its own transform.
 * <p>
 * {@link ItemRenderer#renderStatic} resolves the model, its render passes, its render types and
 * its quads again for every single call, which is a lot of repeated work when the same stack is
 * drawn a dozen times. This class does that resolution once and then only replays the cached
 * quads for every copy, so the cost of a stack no longer grows with the number of copies.
 * <p>
 * Models that are not plain quad lists (custom renderers, Fabric renderer API models, models with
 * per-display-context transforms) keep going through {@link ItemRenderer#renderStatic}.
 */
@Environment(EnvType.CLIENT)
public class BatchedItemRenderer {

	/**
	 * The seed vanilla uses when it collects the quads of a model, see
	 * {@link ItemRenderer#renderModelLists}.
	 */
	private static final long QUAD_SEED = 42L;

	private final ItemRenderer itemRenderer;
	private final ItemStack stack;
	private final ItemDisplayContext context;
	@Nullable
	private final Level level;
	private final int seed;

	/** trident, spyglass and models that are not plain quad lists need the vanilla path */
	private final boolean useVanillaRenderer;
	private final BakedModel model;
	private final boolean fabulous;
	private final boolean animated;
	private final boolean foil;

	@Nullable
	private Pass pass;

	private BatchedItemRenderer(ItemRenderer itemRenderer, ItemStack stack, @Nullable Level level, ItemDisplayContext context, int seed) {
		this.itemRenderer = itemRenderer;
		this.stack = stack;
		this.level = level;
		this.context = context;
		this.seed = seed;
		this.model = itemRenderer.getModel(stack, level, null, seed);
		this.useVanillaRenderer = stack.is(Items.TRIDENT) || stack.is(Items.SPYGLASS) ||
				model.isCustomRenderer() || !model.isVanillaAdapter() ||
				model instanceof TransformTypeDependentItemBakedModel;
		this.fabulous = isFabulous(stack, context);
		this.animated = stack.is(ItemTags.COMPASSES) || stack.is(Items.CLOCK);
		this.foil = stack.hasFoil();
		if (!useVanillaRenderer) {
			this.pass = buildPass();
		}
	}

	/**
	 * Prepares a batch for a stack.
	 * <p>
	 * When one of the {@code prepared} batches holds the same item, its render data is reused, so
	 * the model, the render passes, the render types, the quads and the tint of that item are only
	 * resolved once instead of once per slot.
	 */
	public static BatchedItemRenderer create(ItemRenderer itemRenderer, ItemStack stack, @Nullable Level level,
			ItemDisplayContext context, int seed, List<BatchedItemRenderer> prepared) {
		BatchedItemRenderer batch = new BatchedItemRenderer(itemRenderer, stack, level, context, seed);
		for (BatchedItemRenderer other : prepared) {
			if (batch.canShareWith(other)) {
				batch.pass = other.pass;
				break;
			}
		}
		return batch;
	}

	/**
	 * Two batches can share their render data when they resolve to the same model and hold the same
	 * item, the quads and the tint of an item do not depend on the slot the item is drawn in.
	 */
	private boolean canShareWith(BatchedItemRenderer other) {
		return pass != null && other.pass != null
				&& model == other.model
				&& fabulous == other.fabulous
				&& ItemStack.isSameItemSameComponents(stack, other.stack);
	}

	/**
	 * Draws one copy of the stack, the pose is expected to already hold the transform of the copy.
	 */
	public void render(PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
		if (useVanillaRenderer || pass == null) {
			itemRenderer.renderStatic(stack, context, light, overlay, pose, buffer, level, seed);
			return;
		}
		pose.pushPose();
		model.getTransforms().getTransform(context).apply(false, pose);
		pose.translate(-0.5F, -0.5F, -0.5F);
		putQuads(pose, foilBuffer(buffer, pass.type, pose), pass, light, overlay);
		pose.popPose();
	}

	private Pass buildPass() {
		List<BakedQuad> quads = new ArrayList<>();
		RandomSource random = RandomSource.create();
		for (Direction direction : Direction.values()) {
			random.setSeed(QUAD_SEED);
			quads.addAll(model.getQuads(null, direction, random));
		}
		random.setSeed(QUAD_SEED);
		quads.addAll(model.getQuads(null, null, random));
		return new Pass(ItemBlockRenderTypes.getRenderType(stack, fabulous), quads, tintColors(quads));
	}

	/**
	 * The tint of a quad only depends on the stack, so it is resolved once instead of once per copy.
	 */
	private float[] tintColors(List<BakedQuad> quads) {
		ItemColors colors = itemRenderer.itemColors;
		float[] result = new float[quads.size() * 4];
		for (int i = 0; i < quads.size(); i++) {
			BakedQuad quad = quads.get(i);
			int color = quad.isTinted() ? colors.getColor(stack, quad.getTintIndex()) : -1;
			result[i * 4] = FastColor.ARGB32.red(color) / 255.0F;
			result[i * 4 + 1] = FastColor.ARGB32.green(color) / 255.0F;
			result[i * 4 + 2] = FastColor.ARGB32.blue(color) / 255.0F;
			result[i * 4 + 3] = FastColor.ARGB32.alpha(color) / 255.0F;
		}
		return result;
	}

	private void putQuads(PoseStack pose, VertexConsumer consumer, Pass pass, int light, int overlay) {
		PoseStack.Pose current = pose.last();
		List<BakedQuad> quads = pass.quads;
		float[] colors = pass.colors;
		for (int i = 0; i < quads.size(); i++) {
			consumer.putBulkData(current, quads.get(i), colors[i * 4], colors[i * 4 + 1], colors[i * 4 + 2], colors[i * 4 + 3], light, overlay);
		}
	}

	private VertexConsumer foilBuffer(MultiBufferSource buffer, RenderType type, PoseStack pose) {
		if (animated && foil) {
			pose.pushPose();
			PoseStack.Pose current = pose.last();
			if (context == ItemDisplayContext.GUI) {
				MatrixUtil.mulComponentWise(current.pose(), 0.5F);
			} else if (context.firstPerson()) {
				MatrixUtil.mulComponentWise(current.pose(), 0.75F);
			}
			VertexConsumer consumer = ItemRenderer.getCompassFoilBuffer(buffer, type, current);
			pose.popPose();
			return consumer;
		}
		return fabulous ?
				ItemRenderer.getFoilBufferDirect(buffer, type, true, foil) :
				ItemRenderer.getFoilBuffer(buffer, type, true, foil);
	}

	private static boolean isFabulous(ItemStack stack, ItemDisplayContext context) {
		if (context != ItemDisplayContext.GUI && !context.firstPerson() && stack.getItem() instanceof BlockItem blockItem) {
			Block block = blockItem.getBlock();
			return !(block instanceof HalfTransparentBlock) && !(block instanceof StainedGlassPaneBlock);
		}
		return true;
	}

	private record Pass(RenderType type, List<BakedQuad> quads, float[] colors) {
	}

}
