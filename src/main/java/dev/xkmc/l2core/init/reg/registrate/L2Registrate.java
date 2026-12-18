// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.init.reg.registrate;

import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.builders.NoConfigBuilder;
import com.tterrag.registrate.providers.RegistrateLangProvider;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import dev.xkmc.l2core.util.ConfigInit;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.CreativeModeTab;
import io.github.fabricators_of_create.porting_lib.config.ModConfig;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Fabric port of the L2 registrate base class.
 * <p>
 * Initialization contract on Fabric (replaces the NeoForge mod-bus wiring):
 * <ul>
 * <li>Construct the instance as a static field of the mod init class, exactly as before.</li>
 * <li>Queue all entries through the usual builders (static initializers of the content
 * classes, triggered from the mod initializer).</li>
 * <li>Then call {@link #register()} once, still inside the mod initializer, after every
 * content class has been touched. Registration into vanilla registries is immediate at
 * that point, while Fabric still has the registries unfrozen.</li>
 * </ul>
 * Methods dropped in the port because nothing in the dependent mods uses them and their
 * NeoForge infrastructure does not exist on Fabric: {@code potion}, {@code particle},
 * {@code newRegistry}/{@code RegistryInstance}, {@code generic}, {@code buildL2CreativeTab}.
 */
@SuppressWarnings("unused")
public class L2Registrate extends AbstractRegistrate<L2Registrate> {

	public final NonNullSupplier<Boolean> doDataGen = NonNullSupplier.lazy(() -> System.getProperty("fabric-api.datagen") != null);

	public L2Registrate(String modid) {
		super(modid);
		String name = FabricLoader.getInstance().getModContainer(modid)
				.map(e -> e.getMetadata().getName()).orElse(modid);
		addRawLang(modid + ".title", name);
	}

	public ResourceLocation loc(String id) {
		return ResourceLocation.fromNamespaceAndPath(getModid(), id);
	}

	private boolean initConfig = false;

	public <T extends ConfigInit> T registerClient(Function<ConfigInit.Builder, T> factory) {
		return ConfigInit.register(this, ModConfig.Type.CLIENT, factory);
	}

	public <T extends ConfigInit> T registerUnsynced(Function<ConfigInit.Builder, T> factory) {
		return ConfigInit.register(this, ModConfig.Type.COMMON, factory);
	}

	public <T extends ConfigInit> T registerSynced(Function<ConfigInit.Builder, T> factory) {
		return ConfigInit.register(this, ModConfig.Type.SERVER, factory);
	}

	public void initConfigTitle() {
		if (initConfig) return;
		initConfig = true;
		String name = FabricLoader.getInstance().getModContainer(getModid())
				.map(e -> e.getMetadata().getName()).orElse(getModid());
		addRawLang(getModid() + ".configuration.title", name + " Configuration");
	}

	private final java.util.Set<ResourceKey<?>> registeredEarly = new java.util.HashSet<>();
	private boolean earlyInProgress;

	/**
	 * Registers everything queued for one registry right now, instead of in vanilla registry order
	 * during {@link #register()}. Fabric registers items before mob effects, but food properties
	 * need the effect holders to be bound, so the mod flushes MOB_EFFECT first.
	 */
	public void registerEarly(net.minecraft.core.Registry<?> registry) {
		earlyInProgress = true;
		try {
			onRegister(registry);
			onRegisterLate(registry);
		} finally {
			earlyInProgress = false;
		}
		registeredEarly.add(registry.key());
	}

	@Override
	protected void onRegister(net.minecraft.core.Registry<?> registry) {
		if (!earlyInProgress && registeredEarly.contains(registry.key())) return;
		super.onRegister(registry);
	}

	@Override
	protected void onRegisterLate(net.minecraft.core.Registry<?> registry) {
		if (!earlyInProgress && registeredEarly.contains(registry.key())) return;
		super.onRegisterLate(registry);
	}

	public <T extends MobEffect> NoConfigBuilder<MobEffect, T, L2Registrate> effect(String name, NonNullSupplier<T> sup, String desc) {
		addRawLang("effect." + getModid() + "." + name + ".description", desc);
		addRawLang("effect." + getModid() + "." + name + ".desc", desc);
		return entry(name, cb -> new NoConfigBuilder<>(this, this, name, cb, Registries.MOB_EFFECT, sup));
	}

	public synchronized SimpleEntry<CreativeModeTab> buildModCreativeTab(String name, String def, Consumer<CreativeModeTab.Builder> config) {
		ResourceLocation id = ResourceLocation.fromNamespaceAndPath(getModid(), name);
		defaultCreativeTab(ResourceKey.create(Registries.CREATIVE_MODE_TAB, id));
		return buildCreativeTabImpl(name, addLang("itemGroup", id, def), config);
	}

	private synchronized SimpleEntry<CreativeModeTab> buildCreativeTabImpl(String name, Component comp, Consumer<CreativeModeTab.Builder> config) {
		// Fabric port: tabs are built through FabricItemGroup. NeoForge's withTabsBefore/After
		// ordering hooks do not exist on Fabric; tabs appear in registration order.
		return new SimpleEntry<>(this.generic(self(), name, Registries.CREATIVE_MODE_TAB, () -> {
			var builder = FabricItemGroup.builder().title(comp);
			config.accept(builder);
			return builder.build();
		}).register());
	}

}
