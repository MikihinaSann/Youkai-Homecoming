// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.init;

import dev.xkmc.l2core.init.reg.simple.IngReg;
import dev.xkmc.l2core.init.reg.simple.IngVal;
import dev.xkmc.l2core.init.reg.simple.Reg;
import dev.xkmc.l2core.serial.ingredients.PotionIngredient;

/**
 * Registrations of the vendored L2 core subset.
 * Fabric: {@link #register()} must be called from the mod initializer (once, before
 * recipes load) so the static initializer registers the "l2core:potion" ingredient serializer.
 */
public class L2LibReg {

	public static final String MODID = "l2core";

	public static final Reg REG = new Reg(MODID);

	public static final IngReg INGREDIENT = IngReg.of(REG);
	public static final IngVal<PotionIngredient> ING_POTION = INGREDIENT.reg("potion", PotionIngredient.class);

	public static void register() {
	}

}
