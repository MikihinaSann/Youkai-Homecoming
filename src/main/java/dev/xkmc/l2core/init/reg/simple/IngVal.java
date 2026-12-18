// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.init.reg.simple;

import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/**
 * Handle for a registered custom ingredient serializer.
 * <p>
 * Fabric port deviation: on NeoForge this was {@code Val<IngredientType<T>>}, backed by
 * NeoForge's ingredient type registry. Fabric has no such registry; custom ingredients
 * are registered through {@link CustomIngredientSerializer#register}, which is not a
 * registry and has no holders. This interface therefore exposes the serializer directly
 * instead of a registry holder.
 */
public interface IngVal<T extends CustomIngredient> extends Supplier<CustomIngredientSerializer<T>> {

	CustomIngredientSerializer<T> get();

	ResourceLocation id();

}
