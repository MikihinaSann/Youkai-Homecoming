package dev.xkmc.youkaishomecoming.mixin.effect;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xkmc.youkaishomecoming.content.effect.EmptyEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.MilkBucketItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * replaces NeoForge's EffectCure: milk keeps non-curable effects
 */
@Mixin(MilkBucketItem.class)
public class MilkBucketItemMixin {

	@WrapOperation(method = "finishUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
	public boolean youkaishomecoming$milkCure(LivingEntity entity, Operation<Boolean> original) {
		return EmptyEffect.removeCurable(entity);
	}

}
