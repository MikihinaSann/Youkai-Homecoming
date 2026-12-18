// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2damagetracker.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.xkmc.l2damagetracker.contents.attack.DamageDataExtra;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Player overrides actuallyHurt without calling super: hook its damage stage too.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {

	@ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
	private float l2damagetracker$actuallyHurt$damage(float original, @Local(argsOnly = true) DamageSource source) {
		return DamageDataExtra.onDamage((Player) (Object) this, source, original);
	}

}
