package dev.xkmc.youkaishomecoming.content.item.fluid;

import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.builders.BuilderCallback;
import com.tterrag.registrate.builders.FluidBuilder;
import com.tterrag.registrate.fabric.FluidHelper;
import com.tterrag.registrate.fabric.SimpleFlowableFluid;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.IntSupplier;

/**
 * Registers fluids without bucket or block: the fluid only lives in containers.
 * The fluid is named after its registrate translation key, and rendered with its
 * still/flowing textures tinted by the color of its holder.
 */
public class VirtualFluidBuilder<T extends SimpleFlowableFluid, P> extends FluidBuilder<T, P> {

	private final ResourceLocation stillTexture, flowingTexture;
	private final IntSupplier color;

	public VirtualFluidBuilder(AbstractRegistrate<?> owner, P parent, String name, BuilderCallback callback,
							   ResourceLocation stillTexture, ResourceLocation flowingTexture, IntSupplier color,
							   NonNullFunction<SimpleFlowableFluid.Properties, T> factory) {
		super(owner, parent, name, callback, stillTexture, flowingTexture, factory);
		this.stillTexture = stillTexture;
		this.flowingTexture = flowingTexture;
		this.color = color;
		this.source(factory);
		this.fluidAttributes(() -> new Attributes());
	}

	@Override
	public NonNullSupplier<T> asSupplier() {
		return this::getEntry;
	}

	@Override
	@Environment(EnvType.CLIENT)
	protected void registerDefaultRenderer(T flowing) {
		FluidRenderHandlerRegistry.INSTANCE.register(flowing.getSource(), flowing,
				new SimpleFluidRenderHandler(stillTexture, flowingTexture, color.getAsInt()));
	}

	private static class Attributes implements FluidVariantAttributeHandler {

		@Override
		public Component getName(FluidVariant variant) {
			return Component.translatable(FluidHelper.getDescriptionId(variant.getFluid()));
		}

	}

}
