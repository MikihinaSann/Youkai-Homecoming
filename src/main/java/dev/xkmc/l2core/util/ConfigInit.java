// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.util;

import com.tterrag.registrate.providers.RegistrateLangProvider;
import dev.xkmc.l2core.init.reg.registrate.L2Registrate;
import io.github.fabricators_of_create.porting_lib.config.ConfigRegistry;
import io.github.fabricators_of_create.porting_lib.config.IConfigSpec;
import io.github.fabricators_of_create.porting_lib.config.ModConfig;
import io.github.fabricators_of_create.porting_lib.config.ModConfigSpec;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;

public class ConfigInit {

	private static final ConcurrentHashMap<String, ConfigInit> MAP = new ConcurrentHashMap<>();

	@Nullable
	public static ConfigInit get(String path) {
		return MAP.get(path);
	}

	private String folder = null;
	private String path = "";
	private ModConfig.Type type;
	private IConfigSpec spec;

	public ModConfig.Type getType() {
		return type;
	}

	public IConfigSpec getSpec() {
		return spec;
	}

	public String getPath() {
		return path;
	}

	protected void folder(String str) {
		if (folder != null) throw new IllegalStateException("folder already set to " + folder);
		this.folder = str;
	}

	protected void markL2() {
		folder("l2configs/");
	}

	protected void markPlain() {
		folder("");
	}

	public static <T extends ConfigInit> T register(L2Registrate reg, ModConfig.Type type, Function<Builder, T> factory) {
		var builder = new Builder(reg);
		var ans = factory.apply(builder);
		register(reg, type, builder.build(), ans);
		return ans;
	}

	private static void register(L2Registrate reg, ModConfig.Type type, IConfigSpec spec, ConfigInit val) {
		if (val.folder == null) throw new IllegalStateException("Config must specify folder");
		String modid = reg.getModid();
		String path = val.folder + modid + "-" + type.extension() + ".toml";
		ConfigRegistry.registerConfig(modid, type, spec, path);
		val.path = path;
		val.type = type;
		val.spec = spec;
		MAP.put(path, val);
		reg.initConfigTitle();
		String typeName = RegistrateLangProvider.toEnglishName(type.extension());
		String fileName = modid + ".configuration.section." + path.replaceAll("[-_/]", ".");
		String name = FabricLoader.getInstance().getModContainer(modid)
				.map(e -> e.getMetadata().getName()).orElse(modid);
		String title = name + " " + typeName + " Configuration";
		reg.addRawLang(fileName, title);
		reg.addRawLang(fileName + ".title", title);
	}

	public static class Builder extends ModConfigSpec.Builder {

		private final L2Registrate reg;
		private String text;

		Builder(L2Registrate reg) {
			this.reg = reg;
		}

		@Deprecated
		@Override
		public Builder push(String path) {
			super.push(path);
			return this;
		}

		public Builder push(String path, String name) {
			reg.addRawLang(reg.getModid() + ".configuration." + path, name);
			super.push(path);
			return this;
		}

		public Builder text(String text) {
			this.text = text;
			return this;
		}

		@Override
		public <T> ModConfigSpec.ConfigValue<T> define(List<String> path, ModConfigSpec.ValueSpec value, Supplier<T> defaultSupplier) {
			if (text == null) throw new IllegalStateException("text not specified");
			String key = reg.getModid() + ".configuration." + path.getLast();
			reg.addRawLang(key, text);
			String comment = value.getComment();
			reg.addRawLang(key + ".tooltip", comment == null ? "" : comment);
			text = null;
			return super.define(path, value, defaultSupplier);
		}

	}

}
