package dev.xkmc.youkaishomecoming.content.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;

/**
 * Effects that cannot be cured by milk or by a totem of undying (NeoForge: no {@code EffectCure}s).
 * Fabric has no cure concept, so the milk bucket and the totem call {@link #removeCurable(LivingEntity)}
 * instead of {@link LivingEntity#removeAllEffects()}.
 */
public class EmptyEffect extends MobEffect {

	public EmptyEffect(MobEffectCategory category, int color) {
		super(category, color);
	}

	/**
	 * Removes every active effect except those that cannot be cured.
	 *
	 * @return whether any effect was removed
	 */
	public static boolean removeCurable(LivingEntity entity) {
		boolean removed = false;
		for (MobEffectInstance ins : new ArrayList<>(entity.getActiveEffects())) {
			if (ins.getEffect().value() instanceof EmptyEffect) continue;
			removed |= entity.removeEffect(ins.getEffect());
		}
		return removed;
	}

}
