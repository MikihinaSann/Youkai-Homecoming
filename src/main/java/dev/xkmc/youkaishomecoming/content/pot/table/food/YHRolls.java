package dev.xkmc.youkaishomecoming.content.pot.table.food;

import com.tterrag.registrate.util.entry.ItemEntry;
import dev.xkmc.youkaishomecoming.init.food.EffectEntry;
import dev.xkmc.youkaishomecoming.init.food.FoodType;
import dev.xkmc.youkaishomecoming.init.registrate.YHEffects;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.registry.ModEffects;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public enum YHRolls {
	SHINNKO_MAKI(FoodType.SIMPLE, 6, 0.8f, FoodModelHelper::hosomaki, List.of()),
	KAPPA_MAKI(FoodType.SIMPLE, 6, 0.8f, FoodModelHelper::hosomaki, List.of()),
	TEKKA_MAKI(FoodType.SIMPLE, 7, 1f, FoodModelHelper::hosomaki, List.of(
			new EffectEntry(MobEffects.DOLPHINS_GRACE, 400, 0, 0.2f)
	)),

	EGG_FUTOMAKI(FoodType.SIMPLE, 4, 0.8f, FoodModelHelper::futomaki, List.of()),
	SALMON_FUTOMAKI(FoodType.SIMPLE, 5, 1f, FoodModelHelper::futomaki, List.of()),
	RAINBOW_FUTOMAKI(FoodType.SIMPLE, 6, 1f, FoodModelHelper::futomaki, List.of()),

	CALIFORNIA_ROLL(FoodType.SIMPLE, 5, 0.9f, FoodModelHelper::cali, List.of()),
	ROE_CALIFORNIA_ROLL(FoodType.SIMPLE, 6, 1f, null, List.of(
			new EffectEntry(YHEffects.CRABY, 600, 1, 1),
			new EffectEntry(ModEffects.NOURISHMENT, 600, 0, 1)
	)),
	SALMON_LOVER_ROLL(FoodType.SIMPLE, 7, 1.2f, null, List.of(
			new EffectEntry(MobEffects.CONDUIT_POWER, 400, 0, 0.6f),
			new EffectEntry(ModEffects.NOURISHMENT, 1200, 0, 1)
	)),
	VOLCANO_ROLL(FoodType.SIMPLE, 7, 1.2f, null, List.of(
			new EffectEntry(MobEffects.DOLPHINS_GRACE, 400, 0, 0.6f),
			new EffectEntry(ModEffects.NOURISHMENT, 1200, 0, 1)
	)),
	RAINBOW_ROLL(FoodType.SIMPLE, 8, 1.2f, null, List.of(
			new EffectEntry(MobEffects.CONDUIT_POWER, 400, 0, 0.35f),
			new EffectEntry(MobEffects.DOLPHINS_GRACE, 400, 0, 0.35f),
			new EffectEntry(ModEffects.NOURISHMENT, 1200, 0, 1)
	)),
	;

	@Nullable
	public final FoodTableItemHolder model;
	public final ItemEntry<Item> item, slice;

	YHRolls(FoodType type, int nutrition, float sat,
			@Nullable Function<String, FoodTableItemHolder> modelFactory,
			List<EffectEntry> effs, TagKey<Item>... tags) {
		String name = name().toLowerCase(Locale.ROOT);
		int count = getCount();
		int rollNut = nutrition * count * 2 / 3;
		item = type.build(name, rollNut, sat, tags, scale(effs, count, (int) (nutrition * count * (1 + sat * 2))))
				.model((ctx, pvd) ->
						pvd.generated(ctx, pvd.modLoc("item/food/maki/" + ctx.getName())))
				.register();
		type = switch (type) {
			case SIMPLE -> FoodType.FAST;
			default -> throw new IllegalArgumentException("State should have fast variant");
		};
		slice = type.build(name + "_slice", nutrition, sat, tags, effs)
				.model((ctx, pvd) ->
						pvd.generated(ctx, pvd.modLoc("item/food/maki/" + ctx.getName())))
				.register();

		if (modelFactory != null) {
			this.model = modelFactory.apply(name);
			FoodModelHelper.map(item.getId(), model);
		} else {
			this.model = null;
		}
	}

	private List<EffectEntry> scale(List<EffectEntry> effs, int n, int sat) {
		List<EffectEntry> ans = new ArrayList<>();
		for (var e : effs) {
			var chance = e.chance();
			var dur = e.duration();
			if (chance * n < 1) {
				ans.add(new EffectEntry(e.eff(), dur, e.amplifier(), chance * n));
			} else {
				ans.add(new EffectEntry(e.eff(), (int) (dur * chance * n), e.amplifier(), 1));
			}
		}
		if (sat > 40) {
			ans.add(new EffectEntry(MobEffects.SATURATION, sat - 20, 0));
		}
		return ans;
	}

	public static void init() {

	}

	public int getCount() {
		return name().endsWith("_MAKI") ? 3 : 6;
	}

	public ItemStack sliceStack() {
		return slice.asStack(getCount());
	}

}
