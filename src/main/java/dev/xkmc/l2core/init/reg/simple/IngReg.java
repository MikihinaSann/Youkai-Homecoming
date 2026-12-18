// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.init.reg.simple;

import com.mojang.serialization.MapCodec;
import dev.xkmc.l2serial.serialization.codec.CodecAdaptor;
import dev.xkmc.l2serial.serialization.codec.MapCodecAdaptor;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Registrar for custom ingredient serializers.
 * <p>
 * Fabric port: on NeoForge this registered {@code IngredientType}s into NeoForge's
 * ingredient type registry through a {@code DeferredRegister}. Fabric instead uses
 * {@link CustomIngredientSerializer#register}, which is immediate and not registry-backed.
 * The reflection-based codec generation is preserved: the JSON codec comes from
 * {@link MapCodecAdaptor} and the network codec from {@link CodecAdaptor}, so ingredient
 * classes keep their plain record shapes with no extra serialization code.
 */
public record IngReg(String modid) {

	public static IngReg of(Reg reg) {
		return new IngReg(reg.modid());
	}

	public <R extends CustomIngredient> IngVal<R> reg(String id, Class<R> cls) {
		ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(modid, id);
		MapCodec<R> codec = MapCodecAdaptor.of(cls);
		StreamCodec<RegistryFriendlyByteBuf, R> packet = new CodecAdaptor<>(cls).toNetwork();
		var serializer = new Serializer<R>(rl, codec, packet);
		CustomIngredientSerializer.register(serializer);
		return new IngValImpl<>(serializer);
	}

	private record Serializer<T extends CustomIngredient>(
			ResourceLocation id,
			MapCodec<T> codec,
			StreamCodec<RegistryFriendlyByteBuf, T> packet
	) implements CustomIngredientSerializer<T> {

		@Override
		public ResourceLocation getIdentifier() {
			return id;
		}

		@Override
		public MapCodec<T> getCodec(boolean allowEmpty) {
			return codec;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, T> getPacketCodec() {
			return packet;
		}

	}

	private record IngValImpl<R extends CustomIngredient>(Serializer<R> serializer) implements IngVal<R> {

		@Override
		public CustomIngredientSerializer<R> get() {
			return serializer;
		}

		@Override
		public ResourceLocation id() {
			return serializer.getIdentifier();
		}

	}

}
