package dev.xkmc.youkaishomecoming.init.registrate;

import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.xkmc.danmakuapi.content.item.SpellItem;
import dev.xkmc.danmakuapi.init.registrate.DanmakuItems;
import dev.xkmc.youkaishomecoming.content.spell.player.*;
import dev.xkmc.youkaishomecoming.init.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.init.data.YHTagGen;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;

public class YHDanmaku {

	public static final RegistryEntry<CreativeModeTab> TAB = YoukaisHomecoming.REGISTRATE
			.buildModCreativeTab("danmaku", "Youkai's Danmaku",
					e -> e.icon(DanmakuItems.Bullet.CIRCLE.get(DyeColor.RED)::asStack));

	public static final ItemEntry<SpellItem> REIMU_SPELL;
	public static final ItemEntry<SpellItem> MARISA_SPELL;
	public static final ItemEntry<SpellItem> SANAE_SPELL;
	public static final ItemEntry<SpellItem> KOISHI_SPELL;
	public static final ItemEntry<SpellItem> MYSTIA_SPELL;
	public static final ItemEntry<SpellItem> REMILIA_SPELL;
	public static final ItemEntry<SpellItem> YUKARI_SPELL_LASER;
	public static final ItemEntry<SpellItem> YUKARI_SPELL_BUTTERFLY;
	public static final ItemEntry<SpellItem> CLOWNPIECE_SPELL;

	static {

		YoukaisHomecoming.REGISTRATE.defaultCreativeTab(YHDanmaku.TAB.getKey());

		// spell
		{

			REIMU_SPELL = YoukaisHomecoming.REGISTRATE
					.item("spell_reimu", p -> new SpellItem(
							p.stacksTo(1), ReimuItemSpell::new, true,
							() -> DanmakuItems.Bullet.CIRCLE.get(DyeColor.RED).get()))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/" + ctx.getName())))
					.tag(YHTagGen.PRESET_SPELL)
					.lang("Reimu's Spellcard \"Innate Dream\"")
					.register();

			MARISA_SPELL = YoukaisHomecoming.REGISTRATE
					.item("spell_marisa", p -> new SpellItem(
							p.stacksTo(1), MarisaItemSpell::new, false,
							() -> DanmakuItems.Laser.LASER.get(DyeColor.WHITE).get()))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/" + ctx.getName())))
					.tag(YHTagGen.PRESET_SPELL)
					.lang("Marisa's Spellcard \"Master Spark\"")
					.register();

			SANAE_SPELL = YoukaisHomecoming.REGISTRATE
					.item("spell_sanae", p -> new SpellItem(
							p.stacksTo(1), SanaeItemSpell::new, false,
							() -> DanmakuItems.Bullet.SPARK.get(DyeColor.GREEN).get()))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/" + ctx.getName())))
					.tag(YHTagGen.PRESET_SPELL)
					.lang("Sanae's Spellcard \"Inherited Ritual\"")
					.register();

			MYSTIA_SPELL = YoukaisHomecoming.REGISTRATE
					.item("spell_mystia", p -> new SpellItem(
							p.stacksTo(1), MystiaItemSpell::new, false,
							() -> DanmakuItems.Bullet.MENTOS.get(DyeColor.GREEN).get()))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/" + ctx.getName())))
					.tag(YHTagGen.PRESET_SPELL)
					.lang("Night Sparrow \"Midnight Chorus Master\"")
					.register();

			KOISHI_SPELL = YoukaisHomecoming.REGISTRATE
					.item("spell_koishi", p -> new SpellItem(
							p.stacksTo(1), KoishiItemSpell::new, false,
							() -> DanmakuItems.Laser.LASER.get(DyeColor.BLUE).get()))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/" + ctx.getName())))
					.tag(YHTagGen.PRESET_SPELL)
					.lang("Response \"Youkai Polygraph\"")
					.register();

			REMILIA_SPELL = YoukaisHomecoming.REGISTRATE
					.item("spell_remilia", p -> new SpellItem(
							p.stacksTo(1), RemiliaItemSpell::new, false,
							() -> DanmakuItems.Bullet.BUBBLE.get(DyeColor.RED).get()))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/" + ctx.getName())))
					.tag(YHTagGen.PRESET_SPELL)
					.lang("Scarlet Sign \"Scarlet Meister\"")
					.register();

			YUKARI_SPELL_LASER = YoukaisHomecoming.REGISTRATE
					.item("spell_yukari_laser", p -> new SpellItem(
							p.stacksTo(1), YukariItemSpellLaser::new, false,
							() -> DanmakuItems.Laser.LASER.get(DyeColor.RED).get()))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/spell_yukari")))
					.tag(YHTagGen.PRESET_SPELL)
					.lang("Barrier \"Mesh of Light & Darkness\"")
					.register();

			YUKARI_SPELL_BUTTERFLY = YoukaisHomecoming.REGISTRATE
					.item("spell_yukari_butterfly", p -> new SpellItem(
							p.stacksTo(1), YukariItemSpellButterfly::new, false,
							() -> DanmakuItems.Bullet.BUTTERFLY.get(DyeColor.MAGENTA).get()))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/spell_yukari")))
					.tag(YHTagGen.PRESET_SPELL)
					.lang("Barrier \"Double Black Death Butterfly\"")
					.register();

			CLOWNPIECE_SPELL = YoukaisHomecoming.REGISTRATE
					.item("spell_clownpiece", p -> new SpellItem(
							p.stacksTo(1), ClownItemSpell::new, true,
							() -> DanmakuItems.Laser.LASER.get(DyeColor.RED).get()))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/spell_clownpiece")))
					.tag(YHTagGen.PRESET_SPELL)
					.lang("Hell Sign \"Star and Stripe\"")
					.register();
		}

	}

	public static void register() {
	}

}
