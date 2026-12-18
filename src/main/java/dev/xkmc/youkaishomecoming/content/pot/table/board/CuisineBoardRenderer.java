package dev.xkmc.youkaishomecoming.content.pot.table.board;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.xkmc.l2modularblock.core.BlockTemplates;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.List;

public class CuisineBoardRenderer implements BlockEntityRenderer<CuisineBoardBlockEntity> {

	public CuisineBoardRenderer(BlockEntityRendererProvider.Context ctx) {
	}

	@Override
	public void render(CuisineBoardBlockEntity be, float pTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
		var level = be.getLevel();
		if (level == null) return;
		var list = be.getModel().getModels();
		if (list.isEmpty()) return;
		var manager = Minecraft.getInstance().getModelManager();
		var vc = buffer.getBuffer(RenderType.cutout());
		var dir = be.getBlockState().getValue(BlockTemplates.HORIZONTAL_FACING);
		pose.pushPose();
		pose.translate(0.5, 0, 0.5);
		pose.mulPose(Axis.YP.rotation(dir.toYRot() * Mth.DEG_TO_RAD));
		pose.translate(-0.5, 0, -0.5);
		for (var id : list) {
			var model = ((FabricBakedModelManager) manager).getModel(id);
			renderModelLists(model, light, overlay, pose, vc);
		}
		pose.popPose();
	}

	// vanilla ItemRenderer#renderModelLists / renderQuadList logic, since those are private in vanilla
	private static void renderModelLists(BakedModel model, int light, int overlay, PoseStack pose, VertexConsumer vc) {
		RandomSource random = RandomSource.create();
		for (var dir : Direction.values()) {
			random.setSeed(42L);
			renderQuadList(pose, vc, model.getQuads(null, dir, random), light, overlay);
		}
		random.setSeed(42L);
		renderQuadList(pose, vc, model.getQuads(null, null, random), light, overlay);
	}

	private static void renderQuadList(PoseStack pose, VertexConsumer vc, List<BakedQuad> quads, int light, int overlay) {
		PoseStack.Pose mat = pose.last();
		for (var quad : quads) {
			vc.putBulkData(mat, quad, 1.0F, 1.0F, 1.0F, 1.0F, light, overlay);
		}
	}

}
