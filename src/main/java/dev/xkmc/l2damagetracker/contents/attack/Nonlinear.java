// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2damagetracker.contents.attack;

import it.unimi.dsi.fastutil.floats.Float2FloatFunction;
import net.minecraft.resources.ResourceLocation;

record Nonlinear(ResourceLocation id, DamageModifier.Order order, int priority, Float2FloatFunction func)
		implements DamageModifier {

	@Override
	public float modify(float val) {
		return func.get(val);
	}

	@Override
	public String info(float num) {
		return "-> " + num;
	}

}
