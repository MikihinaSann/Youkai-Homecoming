// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2damagetracker.contents.attack;

import java.util.Deque;

/**
 * Implemented on LivingEntity by dev.xkmc.l2damagetracker.mixin.LivingEntityMixin:
 * the damage computations of the currently running hurt() calls on this entity.
 */
public interface LivingEntityDamageExtra {

	Deque<DamageDataExtra> l2damagetracker$getDamageStack();

}
