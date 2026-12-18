// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2damagetracker.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.xkmc.l2damagetracker.contents.attack.DamageDataExtra;
import dev.xkmc.l2damagetracker.contents.attack.LivingEntityDamageExtra;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayDeque;
import java.util.Deque;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements LivingEntityDamageExtra {

	@Unique
	private final Deque<DamageDataExtra> l2damagetracker$damageStack = new ArrayDeque<>();

	@Override
	public Deque<DamageDataExtra> l2damagetracker$getDamageStack() {
		return l2damagetracker$damageStack;
	}

	/**
	 * Incoming stage (NeoForge LivingIncomingDamageEvent equivalent): after vanilla immunity checks,
	 * before shield blocking and invulnerability-frame handling.
	 */
	@Inject(method = "hurt", cancellable = true, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z"))
	private void l2damagetracker$hurt$incoming(
			DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir,
			@Local(argsOnly = true) LocalFloatRef damage,
			@Share("l2damagetracker$data") LocalRef<DamageDataExtra> share) {
		var data = DamageDataExtra.onIncoming((LivingEntity) (Object) this, source, damage.get());
		if (data == null) {
			cir.setReturnValue(false);
			return;
		}
		damage.set(data.getDamageIncoming());
		l2damagetracker$damageStack.push(data);
		share.set(data);
	}

	@Inject(method = "hurt", at = @At("RETURN"))
	private void l2damagetracker$hurt$end(
			DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir,
			@Share("l2damagetracker$data") LocalRef<DamageDataExtra> share) {
		var data = share.get();
		if (data != null) {
			l2damagetracker$damageStack.removeFirstOccurrence(data);
		}
	}

	/**
	 * Damage stage (NeoForge LivingDamageEvent.Pre equivalent): after armor, resistance and
	 * enchantment protection, before absorption.
	 */
	@ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
	private float l2damagetracker$actuallyHurt$damage(float original, @Local(argsOnly = true) DamageSource source) {
		return DamageDataExtra.onDamage((LivingEntity) (Object) this, source, original);
	}

}
