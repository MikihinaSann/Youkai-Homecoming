package dev.xkmc.youkaishomecoming.content.spell.shooter;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.fastprojectileapi.FastProjectileAPI;
import dev.xkmc.fastprojectileapi.spellcircle.SpellCircleConfig;
import dev.xkmc.fastprojectileapi.spellcircle.SpellComponent;
import dev.xkmc.fastprojectileapi.spellcircle.SpellRenderState;
import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class ShooterRenderer<T extends ShooterEntity> extends EntityRenderer<T> {

	public static final ResourceLocation TEX = YoukaisHomecoming.loc("textures/entities/rumia.png");
	private static final ResourceLocation SPELL = FastProjectileAPI.loc("textures/entities/spell_circle.png");

	public ShooterRenderer(EntityRendererProvider.Context ctx) {
		super(ctx);
	}

	@Override
	public void render(T e, float yaw, float pTick, PoseStack pose, MultiBufferSource buffer, int light) {
		if (e.shouldShowSpellCircle()) {
			ResourceLocation rl = e.getSpellCircle();
			if (rl != null) {
				SpellComponent component = SpellCircleConfig.getFromConfig(rl);
				if (component != null) {
					SpellComponent.RenderHandle handle = new SpellComponent.RenderHandle(pose,
							buffer.getBuffer(SpellRenderState.getSpell(SPELL)),
							e.tickCount + pTick, light);
					pose.pushPose();
					pose.translate(0, e.getBbHeight() / 2, e.getBbWidth());
					float scale = e.getCircleSize(pTick);
					pose.scale(scale / 16f, scale / 16f, scale / 16f);
					component.render(() -> handle);
					pose.popPose();
				}
			}
		}
		super.render(e, yaw, pTick, pose, buffer, light);
	}

	@Override
	public ResourceLocation getTextureLocation(T pEntity) {
		return TEX;
	}

}
