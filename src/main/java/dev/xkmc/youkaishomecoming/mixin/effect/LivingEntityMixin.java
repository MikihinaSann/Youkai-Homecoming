package dev.xkmc.youkaishomecoming.mixin.effect;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xkmc.youkaishomecoming.content.block.plant.rope.RopeLoggedCropBlock;
import dev.xkmc.youkaishomecoming.content.effect.EmptyEffect;
import dev.xkmc.youkaishomecoming.events.EffectEventHandlers;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

	@WrapOperation(method = "addEatEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"))
	public boolean youkaishomecoming$addEffect(LivingEntity user, MobEffectInstance ins, Operation<Boolean> original) {
		return original.call(user, EffectEventHandlers.onEat(user, ins));
	}

	/**
	 * replaces NeoForge's LivingHealEvent
	 */
	@ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
	public float youkaishomecoming$heal(float amount) {
		return EffectEventHandlers.onHeal((LivingEntity) (Object) this, amount);
	}

	/**
	 * replaces NeoForge's IBlockExtension#isLadder for rope-logged crops
	 */
	@WrapOperation(method = "onClimbable", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
	public boolean youkaishomecoming$onClimbable(BlockState state, TagKey<Block> tag, Operation<Boolean> original) {
		return original.call(state, tag) && (tag != BlockTags.CLIMBABLE || RopeLoggedCropBlock.isClimbable(state));
	}

	/**
	 * replaces NeoForge's EffectCure: the totem keeps non-curable effects
	 */
	@WrapOperation(method = "checkTotemDeathProtection", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
	public boolean youkaishomecoming$totemCure(LivingEntity self, Operation<Boolean> original) {
		return EmptyEffect.removeCurable(self);
	}

}
