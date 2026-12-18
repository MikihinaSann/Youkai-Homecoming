// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2damagetracker.contents.attack;

import net.minecraft.resources.ResourceLocation;

record Additive(ResourceLocation id, DamageModifier.Order order, float n) implements DamageModifier {

	@Override
	public float modify(float val) {
		return val + n;
	}

	@Override
	public int priority() {
		return 0;
	}

	@Override
	public String info(float num) {
		return n > 0 ? "+" + n : n + "";
	}

}
