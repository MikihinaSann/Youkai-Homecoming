package dev.xkmc.youkaishomecoming.init.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;

/**
 * Replaces every generated stack by a copy of {@link #result} when the function conditions pass.
 * Applied as a table-level function, this reproduces the NeoForge {@code youkaisfeasts:replace_item}
 * global loot modifier, which replaced the whole drop list with the result.
 */
public class ReplaceItemFunction extends LootItemConditionalFunction {

	public static final MapCodec<ReplaceItemFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i)
			.and(ItemStack.CODEC.fieldOf("result").forGetter(e -> e.result))
			.apply(i, ReplaceItemFunction::new));

	public final ItemStack result;

	protected ReplaceItemFunction(List<LootItemCondition> conditions, ItemStack result) {
		super(conditions);
		this.result = result;
	}

	public static Builder<?> replace(ItemStack result) {
		return simpleBuilder(cond -> new ReplaceItemFunction(cond, result));
	}

	@Override
	public LootItemFunctionType<ReplaceItemFunction> getType() {
		return YHLootModifiers.REPLACE_ITEM.get();
	}

	@Override
	protected ItemStack run(ItemStack stack, LootContext ctx) {
		return result.copy();
	}

}
