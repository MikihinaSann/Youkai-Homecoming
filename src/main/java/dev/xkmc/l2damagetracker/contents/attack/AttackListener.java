// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2damagetracker.contents.attack;

import io.github.fabricators_of_create.porting_lib.entity.events.player.CriticalHitEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiConsumer;

public interface AttackListener {

	default void onPlayerAttack(PlayerAttackCache cache) {
	}

	/**
	 * return true to force a critical hit
	 */
	default boolean onCriticalHit(PlayerAttackCache cache, CriticalHitEvent event) {
		return false;
	}

	default void setupProfile(DamageData attackCache, BiConsumer<LivingEntity, ItemStack> setupProfile) {
	}

	/**
	 * return true to cancel the damage
	 */
	default boolean onAttack(DamageData.Attack cache) {
		return false;
	}

	default void onHurt(DamageData.Offence data) {
	}

	default void onHurtMaximized(DamageData.OffenceMax data) {
	}

	default void onDamage(DamageData.Defence data) {
	}

	default void onDamageFinalized(DamageData.DefenceMax data) {
	}

}
