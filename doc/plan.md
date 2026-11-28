# Port plan: switch Youkai's Homecoming (1.20.1 `main`) to the standalone FastProjectileAPI / DanmakuAPI libraries

Status: **plan only** — no production code has been changed by this document.

Scope: `doc/guide.md`. The goal is to remove the in-tree copies of `dev.xkmc.fastprojectileapi`
and the danmaku/spell subsystem from this mod, depend on the backported 1.20.1 libraries instead,
and restore every host-specific behaviour (graze, hitbox shrink, forbid-danmaku, invulnerability,
hat/abyssal damage, spell-item gating, shooter entities, combat orchestration) through public
events/hooks rather than through copied classes.

---

## 0. Executive summary

| Item | Decision |
|---|---|
| FastProjectileAPI target | `dev.xkmc.fastprojectileapi:fast_projectile_api:3.1.2+1.20.1` |
| DanmakuAPI target | `dev.xkmc.danmakuapi:danmaku_api:3.0.6+1.20.1` |
| Canonical ported consumer | `~/git/touhou/GensokyoLegacy-backport` |
| In-tree source to delete | `src/main/java/dev/xkmc/fastprojectileapi/**`, `content/entity/danmaku/**`, `content/item/danmaku/**`, `content/spell/**` (except host-only spell implementations) |
| In-tree mixins to delete | `youkaishomecoming.mixins.json` → `api.PersistentEntitySectionManagerAccessor`, `api.ServerLevelAccessor` |
| Largest migration risk | registry IDs (`youkaishomecoming:*_danmaku`, `*_laser`, `item_danmaku`, `item_laser`, `danmaku_poof`, damage types) move to the `danmaku_api:` namespace |
| Largest behavioural risk | the library intentionally stubs `GrazeHelper` and removed several host hooks from items/`CardHolder`; those behaviours must be re-hosted |

The library is a **generalisation** of this branch's code, not a drop-in replacement. Most class
bodies are identical; the work is package renames, signature changes, registry/resource moves,
and re-hosting host-only policy.

---

## 1. Reference baseline

| Repo | Path | Version / role |
|---|---|---|
| Host | `~/git/delight/Youkai-Homecoming-1.20` | this branch, `main`, mod `youkaishomecoming` 2.7.2 |
| FastProjectileAPI 1.20.1 | `~/git/touhou/FastProjectileAPI-1.20` | v3.1.2+1.20.1, mod `fast_projectile_api` |
| DanmakuAPI 1.20.1 | `~/git/touhou/DanmakuAPI-1.20` | v3.0.6+1.20.1, mod `danmaku_api` |
| Ported consumer | `~/git/touhou/GensokyoLegacy-backport` | already on the two libs; use as the pattern reference |

Do **not** use `FastProjectileAPI/` or `DanmakuAPI/` without the `-1.20` suffix; those are the
NeoForge 1.21.1 lines.

GensokyoLegacy-backport `libs/` already contains the exact jars, sources, and the transitive
library set this port needs:

- `fast_projectile_api-3.1.2+1.20.1[-sources].jar`
- `danmaku_api-3.0.6+1.20.1[-sources].jar`
- `l2library-2.5.7-slim.jar`, `l2serial-1.2.8.jar`, `l2damagetracker-0.4.4.jar`
- `l2tabs-0.4.0`, `l2screentracker-0.1.6`, `l2modularblock-1.2.1`, `l2itemselector-0.2.1`

---

## 2. Current usage study (this branch)

### 2.1 In-tree FastProjectileAPI

Everything under `src/main/java/dev/xkmc/fastprojectileapi/` is a vendored copy of the library.
The host consumes:

| Area | Classes | Host usage |
|---|---|---|
| Entity base | `SimplifiedEntity`, `SimplifiedProjectile`, `BaseProjectile`, `BaseLaser`, `ProjectileMovement`, `GrazingEntity` | parent classes of every danmaku/laser; movement and erase semantics |
| Collision | `EntityStorageHelper`, `EntityStorageCache`, `SectionCache`, `ProjectileHitHelper`, `LaserHitHelper`, `UserCacheHolder` | fast entity lookup, `fastAdd`, laser hit result |
| Rendering | `render.core.*`, `render.type.*`, `render.virtual.*` | `ProjectileRenderer`, `ProjTypeHolder`, `ProjectileRenderHelper`, `DanmakuManager`, client cache, packet types |
| Spell circle | `SpellCircleHolder`, `SpellCircleLayer`, `SpellComponent`, `SpellCircleConfig` | boss spell-circle rendering and config |

Host-side consumers of the in-tree FPA:

- `content/entity/danmaku/YHBaseDanmakuEntity`, `YHBaseLaserEntity`, `ItemDanmakuEntity`,
  `ItemLaserEntity`, `ItemDanmakuRenderer`, `ItemLaserRenderer`
- `content/entity/youkai/YoukaiEntity` (`DanmakuManager.send`, `UserCacheHolder`)
- `content/item/danmaku/DanmakuItem`, `LaserItem` (`render.core`/`render.type`)
- `init/YoukaisHomecoming` (`FastMapInit`, `DanmakuToClientPacket`, `EraseDanmakuToClient`,
  `SpellCircleConfig`)
- `init/YHClient` (`ProjectileRenderHelper.setup`)
- `content/spell/shooter/ShooterEntity` (`SpellCircleHolder`)
- `src/main/resources/youkaishomecoming.mixins.json` (`api.PersistentEntitySectionManagerAccessor`,
  `api.ServerLevelAccessor`)

### 2.2 In-tree danmaku content

`content/entity/danmaku/`

| File | Role |
|---|---|
| `IYHDanmaku` | host danmaku contract: `damage`, `self`, graze range, hitbox alteration, `shouldHurt`, `source`, `hurtTarget` |
| `YHBaseDanmakuEntity` | serialisable `BaseProjectile` with life/damage/bypass flags |
| `YHBaseLaserEntity` | serialisable `BaseLaser` with prepare/start/end phases |
| `ItemDanmakuEntity` | bullet carrying an `ItemStack`; `DanmakuMover`, `TrailAction`, `controlCode`, graze, poof |
| `ItemLaserEntity` | laser carrying an `ItemStack`; delayed mover, graze, poof |
| `ItemDanmakuRenderer`, `ItemLaserRenderer` | entity renderers built on `ProjectileRenderer` |
| `DanmakuCommander`, `DanmakuHelper`, `DanmakuParticleHelper`, `DanmakuPoofParticle`, `DanmakuPoofParticleOptions` | movement helper, particle/poof support |

`content/item/danmaku/`

| File | Host-only behaviour |
|---|---|
| `DanmakuItem` | touhou-hat / youkai-effect gate, `GrazeHelper.forbidDanmaku`, config cooldowns, half cooldown when hat supports colour, `SpellContainer.track`, render type |
| `LaserItem` | same gate, laser vs pencil timing, delayed mover, render type |
| `SpellItem` | `ISpellItem`, target requirement, graze session registration, fallback target, `YHModConfig` cooldown, `YHLangData` tooltip |
| `CustomSpellItem` | same plus custom-spell editor, ammo cost, `YHModConfig` costs |
| `ISpellItem` | host `castSpell` contract |

### 2.3 In-tree spell subsystem

`content/spell/`

| Package | Contents | Port status |
|---|---|---|
| `spellcard` | `CardHolder`, `LivingCardHolder`, `SpellCard`, `ActualSpellCard`, `SpellCardWrapper`, `ListSpellCard`, `Ticker`, `TrailAction`, `TargetTracker` | mostly library code; `LivingCardHolder`, `TargetTracker`, `prepareShooter`/`targetEntity`/`getDamage` are host additions |
| `mover` | `DanmakuMover`, `MoverInfo`, `MoverOwner`, `CompositeMover`, `PolarMover`, `RectMover`, `ZeroMover`, `TargetPosMover`, `AttachedMover`, `AttachedFreeRotMover`, `FixedDirMover`, `RotateMover` | library has all except `MoverOwner`, `AttachedFreeRotMover`, `FixedDirMover`, `RotateMover` |
| `item` | `ItemSpell`, `PlayerHolder`, `SpellContainer` | library generalises `Player` → `LivingEntity` |
| `player` | preset spell implementations (`ReimuItemSpell`, `MarisaItemSpell`, …) | host content; keep |
| `game` | boss spellcards (`ReimuSpell`, `YukariSpell`, …) | host content; keep |
| `custom` | annotations, data, editor, forms, screen | library moved this to `danmakuapi.content.custom`; host can delete and use the library copy |
| `shooter` | `ShooterEntity`, `ShooterData`, `ShooterRenderer`, health entities | host-only; library has no equivalent |

### 2.4 Host integration points

| Area | Files | Coupling |
|---|---|---|
| Boss combat | `content/entity/youkai/YoukaiEntity` | owns `spellCard`, `targets`, combat progress, `allDanmakus`, `DanmakuManager.send`, `eraseAllDanmaku`, `danmakuHitTarget`, `getDanmakuDamageSource` |
| Graze | `content/capability/GrazeHelper`, `GrazeCapability` | resource/power/bomb, sessions, invul/weak timers, erase, hitbox attribute, client packets |
| Events | `DanmakuLastHitEvent`, `GeneralEventHandlers`, library `DanmakuGrazeEvent` | graze cancellation, last-hit, hat damage-type rewrite, danmaku percentage floor |
| Damage | `init/data/YHDamageTypes` | `youkaishomecoming:danmaku`, `youkaishomecoming:abyssal_danmaku`, tag `youkaishomecoming:danmaku` |
| Registration | `init/registrate/YHDanmaku`, `YHEntities` | all bullet/laser/spell items, `item_danmaku`, `item_laser`, `shooter`, `danmaku_poof` |
| Init | `init/YoukaisHomecoming`, `init/YHClient` | packet handler entries, spell-circle config, renderers, item deco, particle provider |
| Mixins | `youkaishomecoming.mixins.json` | copies of FPA accessors |
| Data | `YHRecipeGen`, `YHTagGen`, `YHLangData`, `YHAdvGen`, `EntityLootGen`, `YHItems` | hard-coded item IDs/tags/lang |

---

## 3. Diff: in-tree code vs the 1.20.1 libraries

### 3.1 FastProjectileAPI

| In-tree | Library | Impact |
|---|---|---|
| `render.core.*`, `render.type.*` | `fastprojectileapi.render.*` (`ProjectileRenderer`, `ProjTypeHolder`, `ProjectileRenderHelper`, `RenderableProjectileType`) | import rewrite; render types are no longer split into `core`/`type` |
| `render.virtual.*` | split: `danmakuapi.content.virtual.*` (danmaku sync) and `fastprojectileapi.render.ClientObjectCache` / `ProjectileRenderHelper.LIST` (generic render cache) | host must stop registering its own virtual cache; lib `DanmakuClient` does it |
| `DanmakuManager` inside FPA | `danmakuapi.content.virtual.DanmakuManager`; `send` now computes a per-player `friendly` flag from `IDanmakuEntity.canHurt`; `erase` unchanged | `YoukaiEntity` import and call signature change; friendly danmaku is now filtered by owner targeting |
| `SimplifiedProjectile.markErased` calls `DanmakuManager.erase` directly | `SimplifiedProjectile.sendErasure(LivingEntity, boolean)` is a protected no-op; subclasses must override | **library gap** — see §5.2; without an override, `SpellContainer.clear()` no longer syncs erasure |
| `EntityStorageCache.get(ServerLevel)` | `get(Level)` and `get(Level, ChoiceType)` with separate client/server caches (`PICKABLE`, `NOPICK`, `SIMPLIFIED`) | host call sites compile after import; client-side collision now supported |
| no `ChoiceType` | new `collision.ChoiceType` | optional; use when a query must include non-pickable / simplified entities |
| `BaseProjectile` | adds `getBoundingBoxForEntityHit()`; `tick()` returns early if `isRemoved()` after a hit | host subclasses should override the new method if they need a custom entity-hit box |
| `SpellCircleLayer` raw `Entity` | generic over `Entity`; `SpellComponent.render(Supplier<RenderHandle>)` | host renderers/config need recompilation; no behavioural change |
| `SpellCircleConfig.getFromConfig` reads `YoukaisHomecoming.SPELL` | reads `FastProjectileAPI.SPELL` | host must stop owning a second `SpellCircleConfig` and use the library's config key (`fast_projectile_api` / `spell`) |
| mixin accessors inside host | `fastprojectileapi.mixin.*` (`PersistentEntitySectionManagerAccessor`, `ServerLevelAccessor`, `ClientLevelAccessor`, `TransientEntitySectionManagerAccessor`) | delete host copies from `youkaishomecoming.mixins.json` |
| no mod entry point | `FastProjectileAPI` initialises `FastMapInit` | host no longer calls `FastMapInit.init()` |

### 3.2 DanmakuAPI entities / API

| In-tree | Library | Notes |
|---|---|---|
| `IYHDanmaku` | `api.IDanmakuEntity` | `self()` now has a default; `shouldHurt` deprecated in favour of owner-level `canHurt`; adds `setClientFriendly`/`isClientFriendly`, `asTraceable()` |
| `IYHDanmaku.source()` uses `YHDamageTypes` + `GeneralEventHandlers.modifyDamageType` | `IDanmakuEntity.source()` uses `DanmakuDamageTypes` + posts `DanmakuDamageEvent` | host hat rewrite becomes an event listener |
| `IYHDanmaku.hurtTarget` has configurable invul-frame logic | `IDanmakuEntity.hurtTarget` uses a fixed 5-tick same-direct-entity check and dispatches to `IYoukaiEntity.danmakuHitTarget` | host invul-frame/percentage/graze-erase policy needs a new hook (§5.2) |
| `alterHitBox` checks `YoukaiEntity.targets` | checks `IYoukaiEntity.isTarget` and `getBoundingBoxForDanmaku` | host `YoukaiEntity` must implement `IYoukaiEntity` |
| `YHBaseDanmakuEntity` | `content.entity.DanmakuBulletEntity` | library class is concrete; adds `clientFriendly` |
| `YHBaseLaserEntity` | `content.entity.DanmakuLaserEntity` | adds `clientFriendly` |
| `ItemDanmakuEntity` | `content.entity.ItemBulletEntity` | item is saved as `"Item"` in NBT (host used l2serial auto-serial) |
| `ItemLaserEntity` | `content.entity.ItemLaserEntity` | same |
| `ItemDanmakuRenderer`, `ItemLaserRenderer` | `ItemBulletRenderer`, `ItemLaserRenderer` | library owns them |
| `DanmakuCommander` | `api.DanmakuCommander` | package move |
| `DanmakuHelper` | `content.entity.DanmakuHelper` | package move + small changes |
| `DanmakuParticleHelper`, `DanmakuPoofParticle*` | `content.particle.*` | library owns particle + `DanmakuItems.POOF` |
| no friendly-to-client packet | `content.entity.DanmakuFriendlyToClient` + `DanmakuTrackHandler` | library syncs "cannot hurt this player" state; host removes its own equivalent |
| no `IYoukaiEntity` | `api.IYoukaiEntity` with `shouldHurt`, `onDanmakuHit`, `onDanmakuImmune`, `danmakuHitTarget`, `isTarget`, `getBoundingBoxForDanmaku` | host `YoukaiEntity` implements it |
| `YHDamageTypes.danmaku/abyssal` | `init.data.DanmakuDamageTypes.danmaku/abyssal`, tag `danmaku_api:danmaku` | registry + tag migration |
| `YHDanmaku.Bullet` 7 types | `DanmakuItems.Bullet` 9 types (`CARD`, `DAGGER` added) | new items; render types `FlatProjectileType`, `ItemModelProjectileType` |
| host `YHDanmaku.Laser` | `DanmakuItems.Laser` | same two types |

### 3.3 Spell cards / movers

| In-tree | Library | Impact |
|---|---|---|
| `CardHolder` with `prepareShooter`, `targetEntity`, `getDamage`, `shoot(Entity)` | `CardHolder` without those; `shoot(SimplifiedProjectile)`; concrete default `prepareDanmaku`/`prepareLaser` using `DanmakuEntities`/`DanmakuItems`; `getDanmakuDamageSource(IDanmakuEntity)` | host `LivingCardHolder` extras must move to a host-only subinterface; every implementation must adopt `shoot(SimplifiedProjectile)` |
| `LivingCardHolder` | removed | replace with host `YHCardHolder`/`LivingCardHolder extends CardHolder` that adds `shooter()`, `prepareShooter`, `targetEntity`, `getDamage` |
| `MoverInfo(int, Vec3, Vec3, MoverOwner)` | `MoverInfo(int, Vec3, Vec3, IDanmakuEntity)` | host-only movers that need `rot()`/`asTraceable()` must get them from `IDanmakuEntity`; `ShooterEntity` is not one |
| `MoverOwner` | removed | see §5.2/§6 |
| `DanmakuMover`, `CompositeMover`, `PolarMover`, `RectMover`, `ZeroMover`, `TargetPosMover`, `AttachedMover` | same package `content.spell.mover` | package move; `AttachedMover` uses `IDanmakuEntity` |
| `AttachedFreeRotMover`, `FixedDirMover`, `RotateMover` | absent | keep as host classes in `youkaishomecoming.content.spell.mover`, adapted to `IDanmakuEntity` |
| `ItemSpell` starts from `Player`, `tick(Player)` | starts from `LivingEntity`, `tick(LivingEntity)`; `holder` is `PlayerHolder` | host preset spells must widen signatures |
| `PlayerHolder` implements `LivingCardHolder` | implements `CardHolder`; `self()` is `LivingEntity` | drop host extras |
| `SpellContainer` uses `youkaishomecoming:spellcards` token | uses `danmaku_api:spellcards` | old player data does not carry over; acceptable for a content port |
| `SpellCard`, `ActualSpellCard`, `SpellCardWrapper`, `ListSpellCard`, `Ticker`, `TrailAction` | same, `IDanmakuEntity` signatures; `ActualSpellCard.addTicker` is now public and supports adding during tick | import rewrite |
| `TargetTracker` | absent | keep host-only if used |
| `content/spell/custom/**` | `danmakuapi.content.custom.**` | delete host copy; update editor/screen imports; lang keys move to `danmaku_api.custom_spell.*` |
| `content/spell/shooter/**` | absent | keep host-only; adapt to `CardHolder` and `MoverInfo` |
| `ISpellItem` / `castSpell` | absent | replace with `DanmakuUseEvent` + `DanmakuTargetEvent`; no host wrapper |

### 3.4 Items, config, lang, registration

| In-tree | Library | Impact |
|---|---|---|
| `DanmakuItem` does hat/effect gate, cooldown config, `SpellContainer.track` | `DanmakuItem.use` posts `DanmakuUseEvent`, then spawns; all customisation is protected hooks (`cooldown`, `consume`, `life`, `newBullet`, `bulletStack`, `spawnBullet`, `buildRenderer`, `modifyFading`) | **decision:** use the lib item directly; restore hat/cooldown/consume in a `DanmakuUseEvent` listener (needs `getHand()`). The gate applies only to `danmaku_api:` items, not danmaku from other mods |
| `LaserItem` same | `LaserItem` same hook design | same event-only approach |
| `SpellItem` has `ISpellItem`, fallback target, session, cooldown config | `SpellItem` has no hooks beyond `use`; cooldown from `DanmakuConfig.SERVER.playerSpellCooldown`; no fallback target; no session | use lib item + `DanmakuTargetEvent` for target/session (§5.2.5) |
| `CustomSpellItem` same + editor | `CustomSpellItem` has editor, no session/fallback/hat gate | same event |
| `YHDanmaku` registration | `DanmakuItems` registers `<color>_<type>_danmaku`, `<color>_laser`, `<color>_pencil`, `custom_spell_ring`, `custom_spell_homing` under `danmaku_api:`; `removeTab(SEARCH)` | host must add lib items to its creative tab and rewrite all item references |
| `YHEntities.ITEM_DANMAKU/ITEM_LASER` | `DanmakuEntities.ITEM_DANMAKU/ITEM_LASER` under `danmaku_api:` | host drops its entity registrations |
| `YHDanmaku.POOF` | `DanmakuItems.POOF` under `danmaku_api:` | host drops particle registration |
| `YHModConfig.COMMON` danmaku/spell values | `DanmakuConfig.SERVER` (`playerDanmakuCooldown`, `playerLaserCooldown`, `playerSpellCooldown`, `playerLaserDuration`, `customSpellMaxDuration`, ring/homing cost) | delete duplicated host config keys; if host needs different defaults, use a listener/own config |
| `YHLangData` danmaku/spell text | `DanmakuLang` (`danmaku_api.tooltip.*`, `danmaku_api.custom_spell.*`) | remove duplicates; host-specific tooltip (hat/effect usage) stays in host lang |
| `YHDamageTypes` danmaku entries | `DanmakuDamageTypes` | keep host-only `koishi_attack`, `rumia_attack`; remove `danmaku`/`abyssal_danmaku` and `DANMAKU_TYPE` or alias to lib tag |
| textures `textures/entities/bullet/<type>/<color>.png` | `danmaku_api:textures/entity/bullet/<type>/<color>.png` | copy/rename assets |
| textures `textures/entities/laser_inner.png`, `laser_outer.png` | `danmaku_api:textures/entity/laser/laser_inner.png`, `laser_outer.png` | copy/rename assets |
| item models `item/bullet/...`, `item/danmaku/<laser>` | `item/bullet/...`, `item/laser/<laser>` (+ `_overlay`) | copy/rename models |
| `YHDanmaku.TAB` | library items are not in it | add via `BuildCreativeModeTabContentsEvent` or a host tab provider |

### 3.5 GensokyoLegacy-backport patterns to copy

| Concern | GL-backport pattern | Host adaptation |
|---|---|---|
| `CardHolder` | `YoukaiCardHolder` record implements lib `CardHolder`; overrides `prepareDanmaku`/`prepareLaser` only to use `getDamage()` from `ATTACK_DAMAGE`; `shoot` = `level().addFreshEntity` | host `YoukaiCardHolder` can implement `LivingCardHolder` (host extras) and use `self`/`shooter`/`targetEntity` |
| `IYoukaiEntity` | `YoukaiCombat extends YoukaiBaseImpl, IYoukaiEntity, SpellCircleHolder`; implements `shouldHurt`, `onDanmakuHit`, `onDanmakuImmune`, `isTarget`, `getBoundingBoxForDanmaku`, spell-circle defaults | host `YoukaiEntity` already has the combat logic; add the two `IYoukaiEntity` methods and keep its `danmakuHitTarget` override |
| Spell ticking | `tickSpell()` calls `spellCard.tick(self.cardHolder)` only when aggressive and circle shown | host keeps `spellCard.tick(this)` in `aiStep` |
| Graze | none | host re-adds via §5 |
| Items | `DanmakuUseEvent` used by custom items | host uses it for hat/effect gate and cooldown |

---

## 4. Port plan

### 4.1 Build and dependency changes

1. Copy the two library jars (and sources, for IDE navigation) into `libs/`:
   `fast_projectile_api-3.1.2+1.20.1.jar`, `danmaku_api-3.0.6.1+1.20.1.jar`.
2. Bump the shared L2 stack to the versions the libraries were built against:
   - `l2library` `2.4.25-slim` → `2.5.7-slim`
   - `l2serial` `1.2.4` → `1.2.8`
   - `l2damagetracker` `0.3.7` → `0.4.4`
   - consider `l2modularblock` `1.1.0` → `1.2.1`, `Registrate` `1.3.11` (already current)
3. Add, following GL-backport:

   ```groovy
   implementation fg.deobf(jarJar("dev.xkmc.fastprojectileapi:fast_projectile_api:3.1.2+1.20.1")) {
       transitive = false
       jarJar.ranged(it, "[3.1.2,)")
   }
   implementation fg.deobf(jarJar("dev.xkmc.danmakuapi:danmaku_api:3.0.6.1+1.20.1")) {
       transitive = false
       jarJar.ranged(it, "[3.0.6,)")
   }
   ```

   **Resolution source:** `flatDir { dirs 'libs' }` is the only repository needed for these
   coordinates. Do not generate a `local-maven/` staging repo; flatDir resolves
   `group:artifact:version` to `libs/artifact-version.jar`, and because no remote repository
   publishes these coordinates, there is no stale duplicate to shadow the local jars. Both the
   host and GL-backport build this way.
   Because `+1.20.1` is a build-metadata suffix, Gradle can read it as a dynamic version;
   GL-backport works around this with
   `def mavenRange = { String v -> "[${v.split('\\+')[0]},)" }` and uses
   `jarJar.ranged(it, mavenRange(version))`.
4. Bump Forge to at least `47.4.28` if `l2library 2.5.7` fails to load on `47.1.3` (GL uses
   `47.4.28`). Verify before changing; a Forge bump is a separate risk.
5. Do **not** jar-in-jar the L2 libraries twice. GL-backport keeps `l2library`/`l2serial` as plain
   `implementation` and only jar-in-jars `l2damagetracker` + the two new libs.
6. Keep the host `mixin` block; only the `api.*` entries are removed.

### 4.2 Phase 1 — remove the vendored libraries and wire the external ones

1. Delete `src/main/java/dev/xkmc/fastprojectileapi/**`.
2. Delete the library-owned danmaku files:
   - `content/entity/danmaku/IYHDanmaku.java`, `YHBaseDanmakuEntity.java`, `YHBaseLaserEntity.java`,
     `ItemDanmakuEntity.java`, `ItemLaserEntity.java`, `ItemDanmakuRenderer.java`,
     `ItemLaserRenderer.java`, `DanmakuCommander.java`, `DanmakuHelper.java`,
     `DanmakuParticleHelper.java`, `DanmakuPoofParticle.java`, `DanmakuPoofParticleOptions.java`
   - `content/item/danmaku/DanmakuItem.java`, `LaserItem.java` (delete; use the library items
     directly and restore host policy in `DanmakuUseEvent`; see 4.3 and 4.5)
   - `content/spell/custom/**` (use `danmakuapi.content.custom.**`)
   - `content/spell/spellcard/{CardHolder,SpellCard,ActualSpellCard,SpellCardWrapper,ListSpellCard,Ticker,TrailAction}.java`
   - `content/spell/mover/{DanmakuMover,CompositeMover,PolarMover,RectMover,ZeroMover,TargetPosMover,AttachedMover,MoverInfo}.java`
   - `content/spell/item/{ItemSpell,PlayerHolder,SpellContainer}.java`
3. Remove `api.PersistentEntitySectionManagerAccessor` and `api.ServerLevelAccessor` from
   `youkaishomecoming.mixins.json` (the library ships equivalent mixins).
4. Remove host packet registrations for `DanmakuToClientPacket` and `EraseDanmakuToClient` from
   `YoukaisHomecoming.HANDLER`; the library owns them.
5. Remove `FastMapInit.init()` from `YoukaisHomecoming.commonSetup`; `FastProjectileAPI` does it.
6. Remove `YoukaisHomecoming.SPELL`; use `FastProjectileAPI.SPELL` / `SpellCircleConfig.getFromConfig`.
7. Compile and fix imports. Expect the bulk of errors to be `dev.xkmc.fastprojectileapi.render.core|type|virtual`
   → `dev.xkmc.fastprojectileapi.render` / `dev.xkmc.danmakuapi.content.virtual`.

### 4.3 Phase 2 — migrate danmaku entities, items, and damage

1. Replace every `IYHDanmaku` with `IDanmakuEntity`.
2. Replace `ItemDanmakuEntity` with `ItemBulletEntity`, `ItemLaserEntity` with the library one.
3. Replace `YHEntities.ITEM_DANMAKU`/`ITEM_LASER` with `DanmakuEntities.ITEM_DANMAKU`/`ITEM_LASER`.
4. Replace `YHDanmaku.Bullet`/`Laser` with `DanmakuItems.Bullet`/`Laser`; add `CARD`/`DAGGER`
   handling where the host switches on bullet type (render type, recipes, tags, loot).
5. Replace `YHDanmaku.POOF` with `DanmakuItems.POOF`; delete host particle classes/registration.
6. Damage:
   - delete `YHDamageTypes.DANMAKU`, `ABYSSAL`, `DANMAKU_TYPE`, `danmaku()`, `abyssal()`;
   - use `DanmakuDamageTypes.danmaku/abyssal` and `DanmakuDamageTypes.DANMAKU_TYPE`;
   - update `YoukaiEntity.hurtFinalImpl` to `source.is(DanmakuDamageTypes.DANMAKU_TYPE)`;
   - update `GeneralEventHandlers.onDamage` to the lib tag;
   - update `ReimuEntity`/`YukariEntity`/`ReimuSpell`/`YukariSpell`/`ReimuHairbandItem` to
     `DanmakuDamageTypes.abyssal`.
7. Item use — **decision: use the library `DanmakuItem`/`LaserItem` directly**, no host
   subclasses:
   - restore the hat/effect gate, cooldown halving, and consume policy in one `DanmakuUseEvent`
     listener, but only for items registered under `danmaku_api:`; danmaku items from other mods
     (e.g. GensokyoLegacy's coin/dagger/trident) keep their own use rules;
   - `GrazeHelper.forbidDanmaku` stays library-side and applies to every library-based danmaku
     item, because other mods such as GensokyoLegacy call it themselves;
   - the listener needs the `InteractionHand`, so add `DanmakuUseEvent.getHand()` (§5.2.6);
   - only fall back to a thin host subclass if a different spawn path is later required.
8. Add the library items to the host creative tab (`BuildCreativeModeTabContentsEvent` or a
   `L2Registrate` tab provider), because the library removes them from `SEARCH`.

### 4.4 Phase 3 — spell subsystem

1. `CardHolder`:
   - delete host `CardHolder`;
   - create `content/spell/spellcard/YHCardHolder` (or keep the name `LivingCardHolder`) that
     `implements dev.xkmc.danmakuapi.content.spell.spellcard.CardHolder` and adds:
     `LivingEntity shooter()`, `ShooterEntity prepareShooter(ShooterData, SpellCard)`,
     `@Nullable LivingEntity targetEntity()`, `float getDamage(DanmakuBullet/DanmakuLaser type)`.
   - change `shoot(Entity)` to `shoot(SimplifiedProjectile)` everywhere; host `YoukaiEntity`
     should keep its own virtual-danmaku list and call `DanmakuManager.send` from
     `danmakuapi.content.virtual`.
2. `MoverInfo` / `MoverOwner`:
   - use lib `MoverInfo(int, Vec3, Vec3, IDanmakuEntity)`;
   - for host-only movers (`AttachedFreeRotMover`, `FixedDirMover`, `RotateMover`), read `rot()` /
     owner from `IDanmakuEntity.self()`:
     `info.self().self().getOwner()`, `ProjectileMovement.of(...).rot()`, etc.;
   - `ShooterEntity` is **not** an `IDanmakuEntity` (it is a `LivingEntity`, not a
     `SimplifiedProjectile`). Resolve this before porting `ShooterEntity`:
     - preferred: make `MoverInfo` generic over a small `MoverOwner` interface
       (`Entity self()`, `Vec3 rot()`, `TraceableEntity asTraceable()`) and have
       `IDanmakuEntity extend MoverOwner`; this is a library change (§5.2);
     - fallback: give `ShooterEntity` a private `MoverInfo` adapter that wraps `this` in a
       throwaway `IDanmakuEntity` implementation, or keep a project-local mover path for shooters.
3. `ItemSpell` / `PlayerHolder` / `SpellContainer`:
   - use `danmakuapi.content.spell.item.*`;
   - widen host preset spell signatures from `Player` to `LivingEntity`;
   - update `PlayerHolder` uses (`getDamage` no longer exists; use `type.damage()` or a host
     `YHPlayerHolder`).
4. `ActualSpellCard.addTicker` is now public; no host change needed beyond imports.
5. `content/spell/custom/**`: delete; update `CustomSpellItem`, editor screen, `SpellSetToServer`,
   and `YoukaisHomecoming.HANDLER` to the `danmakuapi` versions. Lang keys move to
   `danmaku_api.custom_spell.*`.
6. `ShooterEntity`: keep host-only, but:
   - make it implement the host `YHCardHolder` (so it can create danmaku);
   - adapt its mover call to the chosen `MoverInfo` strategy;
   - `prepareShooter` lives on the host interface, not on lib `CardHolder`.
7. `YoukaiEntity`:
   - replace `LivingCardHolder` with `YHCardHolder` (or implement both);
   - `shoot(Entity)` → `shoot(SimplifiedProjectile)`;
   - update `spellCard.tick(this)` to pass the host card holder if required;
   - implement `IYoukaiEntity`: `shouldHurt`, `onDanmakuHit`, `onDanmakuImmune`, `isTarget`,
     `getBoundingBoxForDanmaku`;
   - keep `danmakuHitTarget` override for graze erase / skip / percentage damage.

### 4.5 Phase 4 — re-host host-specific behaviour

1. **Graze** — keep `GrazeCapability`, but route it through the library's stubbed `GrazeHelper`
   (see §5). `GrazeCapability.tick` can keep writing `GrazeHelper.globalInvulTime` /
   `globalForbidTime` for the item deco.
2. **Hitbox shrink** — `GrazeHelper.getHitBoxShrink` must return `-player.getAttributeValue(HITBOX)`
   because the host `HITBOX` attribute is `NEGATIVE` (range `-0.2..1`) and the old host code
   negated it before building the AABB.
3. **Forbid danmaku** — `GrazeHelper.forbidDanmaku` must return `cap.isInvul() || cap.isWeak()`.
4. **Invul frames** — accept the library's fixed 5-tick same-direct-entity check. The host
   `invulFrameForDanmaku` config is retired; no pre-hurt hook is added (see §5.2.2). Keep the
   percentage floor in the existing `LivingDamageEvent` handler and graze erase in
   `IYoukaiEntity.danmakuHitTarget`.
5. **Hat / abyssal damage** — replace `GeneralEventHandlers.modifyDamageType` with a
   `DanmakuDamageEvent` listener; keep `TouhouHatItem.modifyDamageType` but change its parameter
   from `IYHDanmaku` to `IDanmakuEntity`. `ReimuHairbandItem` returns `DanmakuDamageTypes.abyssal`.
6. **Spell items** — use the new `DanmakuTargetEvent` (§5.2.5) for fallback target/session.
   Spell items never had the hat/effect gate, so they stay outside the `DanmakuUseEvent` policy.
   No host `SpellItem` wrapper unless a later requirement appears.
7. **Last hit / sessions** — keep `DanmakuLastHitEvent` and `GrazeCapability` session logic in the
   host; it is not library concern.
8. **Combat progress / erase-on-miss / healing** — keep in `YoukaiEntity`; only the `IDanmakuEntity`
   type changes.

### 4.6 Phase 5 — registration, resources, and data migration

1. `YHDanmaku`:
   - keep only host preset spell items (`REIMU_SPELL`, …) and the creative tab;
   - delete bullet/laser/custom-spell/particle registration;
   - update `YHItems` init order and `defaultCreativeTab`.
2. `YHEntities`: delete `ITEM_DANMAKU`, `ITEM_LASER`; keep `SHOOTER`.
3. `YHRecipeGen`:
   - rewrite all `YHDanmaku.Bullet`/`Laser` references to `DanmakuItems.Bullet`/`Laser`;
   - recipe result IDs change from `youkaishomecoming:<color>_<type>_danmaku` to
     `danmaku_api:<color>_<type>_danmaku`; same for lasers and custom spells;
   - add recipes for `CARD`/`DAGGER` if desired.
4. `YHTagGen`:
   - replace host `danmaku/<type>` and `laser/<type>` tags with the library tags
     (`DanmakuTagGen.item("danmaku/...")`, `.../laser/...`) or add aliases;
   - keep `CUSTOM_SPELL` only if the host still owns custom spell items (it should not).
5. `YHLangData`:
   - delete duplicated danmaku/spell keys (now `DanmakuLang`);
   - keep host-only `usage_danmaku`, hat/effect text, and host spell item names.
6. `YHAdvGen`, `EntityLootGen`: update item references to `DanmakuItems`.
7. Assets:
   - copy `assets/youkaishomecoming/textures/entities/bullet/**` to
     `assets/danmaku_api/textures/entity/bullet/**`;
   - copy laser textures to `assets/danmaku_api/textures/entity/laser/**`;
   - copy item models from `item/danmaku/<laser>` to `item/laser/<laser>` (library paths) or
     override the library model locations;
   - the library ships its own particle assets; delete host `danmaku_poof` assets if unused.
8. World/data migration — **ship a data fix**, do not just document the break:
   - Add a `MissingMappingsEvent` handler (e.g. `events/RegistryRemapHandler`, registered on the
     Forge event bus) for the static registries:
     - items: `youkaishomecoming:<color>_<type>_danmaku` → `danmaku_api:<color>_<type>_danmaku`,
       `youkaishomecoming:<color>_laser` → `danmaku_api:<color>_laser`,
       `youkaishomecoming:<color>_pencil` → `danmaku_api:<color>_pencil`,
       `youkaishomecoming:custom_spell_ring`/`custom_spell_homing` → the `danmaku_api:` equivalents;
     - entity types: `youkaishomecoming:item_danmaku` → `danmaku_api:item_danmaku`,
       `youkaishomecoming:item_laser` → `danmaku_api:item_laser`;
     - particle types: `youkaishomecoming:danmaku_poof` → `danmaku_api:danmaku_poof`.
     Resolve each target with `ForgeRegistries.*.getValue(new ResourceLocation("danmaku_api", path))`
     and call `mapping.remap(target)`; if the target is absent, `mapping.ignore()`.
   - Damage types are a datapack registry and are **not** covered by `MissingMappingsEvent`. Keep
     compatibility JSON at `data/youkaishomecoming/damage_type/danmaku.json` and
     `.../abyssal_danmaku.json` (copies of the library definitions) so old
     `youkaishomecoming:danmaku` sources still resolve, and add both IDs to
     `data/danmaku_api/tags/damage_type/danmaku.json` so they behave like lib danmaku.
   - Keep compatibility item tags under `youkaishomecoming:danmaku/<type>` and
     `youkaishomecoming:laser/<type>` that point at the `danmaku_api:` items, so third-party
     recipes/datapacks written against the old tag names keep working.
   - Recipes, loot, advancements, and lang generated by the host use the new IDs. The host's own
     `danmaku`/`laser` tags reference the alias tags so `DANMAKU_SHOOTER`/graze checks still cover
     library items.
   - `SpellContainer` token: `youkaishomecoming:spellcards` → `danmaku_api:spellcards`.
     **Accepted:** no migration; active spells are short-lived and are simply dropped on update.
   - Verify the remap against a world saved on the current build: old bullet stacks, old
     `item_danmaku` entities, and old damage sources must resolve to the new IDs without log spam.

### 4.7 Phase 6 — client

1. `YHClient`:
   - remove the `YHDanmaku.Bullet/Laser` render warm-up loops;
   - remove `ProjectileRenderHelper.setup()` (library `DanmakuClient` does it);
   - remove `DanmakuItemDeco` registration for lib items (library `DanmakuClient` does it);
   - remove `YHDanmaku.POOF` particle provider (library `DanmakuClient` does it);
   - keep host-only registrations (hats, wings, overlays, recipe tabs).
2. Remove host `DanmakuItemDeco` if it duplicates the library one; if the host needs a different
   forbid colour, keep a subclass and register it after the library (last registration wins in
   Forge item decorations; verify).
3. `YoukaiEntity` rendering: `SpellCircleLayer` is now generic over `Entity`; update the renderer
   signature and `SpellComponent` usage.
4. `ShooterRenderer` / `ShooterEntity` spell circle: use `FastProjectileAPI.SPELL` config and the
   generic layer.

### 4.8 Phase 7 — cleanup and verification

- Delete now-unused host classes/imports (`IYHDanmaku`, base danmaku/laser, host renderers,
  custom spell copy, host `MoverOwner`).
- Run `./gradlew compileJava`, `runData`, and a client/server smoke test.
- Verify the checklist in §7.

### 4.9 File-level action table

Legend: **D** delete, **R** replace with library type/import, **M** modify, **K** keep host-only.

| File | Action | Notes |
|---|---|---|
| `src/main/java/dev/xkmc/fastprojectileapi/**` | D | use external FPA |
| `content/entity/danmaku/IYHDanmaku.java` | D | `IDanmakuEntity` |
| `content/entity/danmaku/YHBaseDanmakuEntity.java` | D | `DanmakuBulletEntity` |
| `content/entity/danmaku/YHBaseLaserEntity.java` | D | `DanmakuLaserEntity` |
| `content/entity/danmaku/ItemDanmakuEntity.java` | D | `ItemBulletEntity` |
| `content/entity/danmaku/ItemLaserEntity.java` | D | library `ItemLaserEntity` |
| `content/entity/danmaku/ItemDanmakuRenderer.java` | D | `ItemBulletRenderer` |
| `content/entity/danmaku/ItemLaserRenderer.java` | D | library renderer |
| `content/entity/danmaku/DanmakuCommander.java` | D | `api.DanmakuCommander` |
| `content/entity/danmaku/DanmakuHelper.java` | D | `content.entity.DanmakuHelper` |
| `content/entity/danmaku/DanmakuParticleHelper.java` | D | `content.particle.DanmakuParticleHelper` |
| `content/entity/danmaku/DanmakuPoofParticle*.java` | D | `content.particle.*` + `DanmakuItems.POOF` |
| `content/item/danmaku/DanmakuItem.java` | D/R | use `danmakuapi.content.item.DanmakuItem` directly; hat/cooldown via `DanmakuUseEvent` |
| `content/item/danmaku/LaserItem.java` | D/R | use lib `LaserItem` directly; same event listener |
| `content/item/danmaku/SpellItem.java` | D/R | use lib `SpellItem`; target/session via `DanmakuTargetEvent` |
| `content/item/danmaku/CustomSpellItem.java` | D/R | use lib `CustomSpellItem`; same event |
| `content/item/danmaku/ISpellItem.java` | D | event-driven replacement (`DanmakuUseEvent`/`DanmakuTargetEvent`) |
| `content/spell/spellcard/CardHolder.java` | D | lib `CardHolder` |
| `content/spell/spellcard/LivingCardHolder.java` | M | host `YHCardHolder implements CardHolder` |
| `content/spell/spellcard/SpellCard*.java`, `ListSpellCard`, `Ticker`, `TrailAction` | R | lib types |
| `content/spell/spellcard/TargetTracker.java` | K | host-only if used |
| `content/spell/mover/*` | R/K | lib types + host-only movers |
| `content/spell/item/*` | R | lib types; widen `LivingEntity` |
| `content/spell/custom/**` | D | `danmakuapi.content.custom.**` |
| `content/spell/player/**` | M | widen `Player` → `LivingEntity` |
| `content/spell/game/**` | M | `IDanmakuEntity`, `DanmakuItems`, `DanmakuDamageTypes` |
| `content/spell/shooter/**` | M | host-only; adapt `MoverInfo`/`CardHolder` |
| `content/entity/youkai/YoukaiEntity.java` | M | implement `IYoukaiEntity`; `shoot(SimplifiedProjectile)`; lib `DanmakuManager`; tag |
| `content/entity/{rumia,reimu,boss,fairy}/**` | M | `ItemBulletEntity`, `IDanmakuEntity`, `DanmakuDamageTypes` |
| `content/capability/GrazeHelper.java` | M | becomes host policy provider for lib `GrazeHelper` |
| `content/capability/GrazeCapability.java` | M | unchanged logic; route through hooks |
| `events/GeneralEventHandlers.java` | M | `DanmakuDamageEvent` listener; tag |
| `events/DanmakuGrazeEvent.java` | D | use `danmakuapi.api.DanmakuGrazeEvent`; the library posts it before the handler |
| `events/DanmakuLastHitEvent.java` | K | host-only |
| `init/YoukaisHomecoming.java` | M | drop lib packets/config/`FastMapInit`; register lib items in tab |
| `init/YHClient.java` | M | drop lib render/deco/particle setup |
| `content/client/DanmakuItemDeco.java` | D/M | library `DanmakuItemDeco` already reads `GrazeHelper.globalForbidTime` |
| `init/registrate/YHDanmaku.java` | M | keep host spell items + tab only |
| `init/registrate/YHEntities.java` | M | drop `ITEM_DANMAKU`/`ITEM_LASER` |
| `init/data/YHDamageTypes.java` | M | drop danmaku/abyssal; keep koishi/rumia |
| `init/data/{YHRecipeGen,YHTagGen,YHLangData,YHAdvGen}.java` | M | lib item IDs/tags/lang |
| `init/loot/EntityLootGen.java` | M | lib item entries |
| `youkaishomecoming.mixins.json` | M | remove `api.*` accessors |
| `build.gradle`, `gradle.properties` | M | libs + L2 bumps |
| assets under `textures/entities/**`, `models/item/**` | M | move/rename to `danmaku_api` paths |

---

## 5. Required DanmakuAPI changes: new events and hooks

This is the answer to the guide's last deliverable. It is split into (A) what already exists and
needs no change, (B) library changes this host genuinely needs, and (C) host-only work that must
**not** be pushed into the library.

### 5.1 Already provided — use as-is

| API | Use in this port |
|---|---|
| `IDanmakuEntity` | replaces `IYHDanmaku`; `canHurt`, `source`, `hurtTarget`, `alterHitBox`, `asTraceable` |
| `IYoukaiEntity` | `shouldHurt`, `onDanmakuHit`, `onDanmakuImmune`, `danmakuHitTarget`, `isTarget`, `getBoundingBoxForDanmaku` |
| `DanmakuUseEvent` | cancel use, change cooldown, change consume; host hat/effect gate for preset `danmaku_api:` bullets/lasers only |
| `DanmakuDamageEvent` | rewrite damage source; host hat/abyssal logic |
| `DanmakuHurtEvent` | player-vs-target predicate; host session/weak/mob rules |
| `CardHolder` | `center`, `forward`, `target`, `random`, `prepareDanmaku`, `prepareLaser`, `shoot`, `self`, `getDanmakuDamageSource`, `targetVelocity` |
| `DanmakuConfig.SERVER` | cooldowns/durations/custom-spell costs |
| `DanmakuDamageTypes` | `danmaku`, `abyssal`, tag `danmaku_api:danmaku` |
| `DanmakuItems`/`DanmakuEntities` | items, entities, particle |
| `ProjectileRenderHelper.LIST` + `ClientObjectCache` | client render cache registration |
| `DanmakuTrackHandler` + `DanmakuFriendlyToClient` | per-player friendly rendering |

### 5.2 Library changes needed (events/hooks to add)

These are the gaps found by comparing the host's required behaviour with the 1.20.1 library.

#### 5.2.1 `GrazeHelper` must be pluggable (highest priority)

The library's `GrazeHelper` is deliberately inert:

```java
public static void graze(Player entity, GrazingEntity e) { }
public static float getHitBoxShrink(Player player) { return 0; }
public static boolean forbidDanmaku(Player player) { return false; }
```

Host needs all three. Add a small provider/registration API, e.g.:

```java
public interface GrazeHandler {
    void onGraze(Player player, GrazingEntity danmaku);
    float hitBoxShrink(Player player);
    boolean forbidDanmaku(Player player);
    default boolean isInvulnerable(Player player) { return false; }
}

public static void setHandler(GrazeHandler handler) { ... }
```

`isInvulnerable` is checked before `DanmakuGrazeEvent` so hosts can preserve the old
"no graze during post-hit invulnerability" ordering. `globalInvulTime` / `globalForbidTime`
remain public statics written by the host for client fading/deco.

or, keeping the event style used elsewhere:

- `DanmakuGrazeEvent(Player, GrazingEntity)` — posted by `GrazeHelper.graze`, cancelable;
- `DanmakuHitBoxEvent(Player, float shrink)` — mutable shrink value;
- `DanmakuForbidEvent(Player, boolean forbidden)` — mutable answer.

**Decision:** use the handler object for the hot paths (`onGraze`, `hitBoxShrink`, `forbidDanmaku`,
plus an `isInvulnerable` gate), and keep `DanmakuGrazeEvent` as a separate cancelable content
event posted from `graze()`. Do not add per-tick hitbox/forbid events.

Host mapping:

```java
GrazeHelper.setHandler(new GrazeHandler() {
    public void onGraze(Player p, GrazingEntity e) { GrazeCapability.HOLDER.get(p).graze(); }
    public float hitBoxShrink(Player p) { return (float) -p.getAttributeValue(YHAttributes.HITBOX.get()); }
    public boolean forbidDanmaku(Player p) {
        var cap = GrazeCapability.HOLDER.get(p);
        return cap.isInvul() || cap.isWeak();
    }
});
```

#### 5.2.2 No pre-hurt hook — accept the 5-tick default

`IDanmakuEntity.hurtTarget` hard-codes:

```java
if (last != null && last.getDirectEntity() instanceof IDanmakuEntity && time + 5 > target.tickCount) return;
```

**Decision:** keep this default. The host retires `YHModConfig.COMMON.invulFrameForDanmaku` and
does **not** ask the library for a pre-hurt event. The remaining host policy stays where it already
runs today:

- percentage-damage floor: `GeneralEventHandlers` on `LivingDamageEvent` (unchanged);
- graze erase/skip: `IYoukaiEntity.danmakuHitTarget` / `GrazeCapability.performErase` (unchanged);
- special-case target checks (`Player`, `YoukaiEntity`): the `IYoukaiEntity` callbacks.

`DanmakuDamageEvent` remains the only damage-pipeline event the host needs (for the hat/abyssal
source rewrite). Do not add a `DanmakuAttackEvent` or `beforeHurt` hook for this port.

#### 5.2.3 Erasure sync for `SpellContainer.clear()`

`SimplifiedProjectile.markErased` calls `sendErasure`, but the 1.20.1 FPA default is empty and no
DanmakuAPI entity overrides it. Host `SpellContainer.clear` and `GrazeCapability.performErase`
therefore stop syncing erasure to clients.

Fix in DanmakuAPI (preferred):

```java
// DanmakuBulletEntity / DanmakuLaserEntity
@Override
protected void sendErasure(LivingEntity le, boolean kill) {
    DanmakuManager.erase(le, this, kill);
}
```

or add a default implementation in a shared `IDanmakuEntity`-aware base class. This is a real
functional regression if not fixed.

#### 5.2.4 A `MoverOwner` abstraction for non-danmaku shooters

`MoverInfo` is `(int tick, Vec3 prevPos, Vec3 prevVel, IDanmakuEntity self)`. Host
`ShooterEntity` is a `LivingEntity` that owns a mover and needs `rot()`/`asTraceable()` but is not
a `SimplifiedProjectile`. Options:

1. **Library change (cleanest):** introduce
   ```java
   public interface MoverOwner {
       Entity self();
       Vec3 rot();
       TraceableEntity asTraceable();
   }
   ```
   make `IDanmakuEntity extends MoverOwner` (with defaults delegating to `self()`), and change
   `MoverInfo` to hold `MoverOwner`. Existing danmaku movers only need `info.self().self().rot()`
   rewritten to `info.self().rot()`; other `info.self()` users that need danmaku-only methods must
   cast.
2. **Host-only adapter:** keep `MoverInfo` as-is and give `ShooterEntity` an adapter
   `IDanmakuEntity` that throws on unused methods. Ugly and fragile.
3. **Host-only mover path:** keep a parallel `YHMoverInfo` for shooters. Duplicates the mover
   API.

**Decision:** option 1 — generalize `MoverOwner` in the library and make `IDanmakuEntity extend
MoverOwner`. Do not use a host adapter or a parallel mover path.

#### 5.2.5 Spell-item target resolution hook

Host `SpellItem`/`CustomSpellItem` do:

- `GrazeHelper.addSession(player, target)` when a raycast target exists;
- fallback to `GrazeHelper.getTarget(player)` when `requireTarget` and no raycast target;
- cancel when neither is available.

Library `SpellItem`/`CustomSpellItem` have no equivalent and no overridable method. Add either:

- `DanmakuTargetEvent(Player, @Nullable LivingEntity target, boolean requireTarget)` — mutable
  target, cancelable; posted before the target check in both items;
- or protected `@Nullable LivingEntity resolveTarget(Player player, boolean requireTarget)` on
  both items.

**Decision:** add `DanmakuTargetEvent` and post it before the target check in both items. The host
uses it to supply the fallback target and to register the graze session in one place. The
protected-method alternative is not used.

#### 5.2.6 `DanmakuUseEvent` ergonomics (required for the event-only item strategy)

Current event carries `player`, `stack`, `cooldown`, `consume`. Host hat logic also needs the
`InteractionHand` (to distinguish main/offhand) and possibly the level. Add `getHand()` (and
`getLevel()` if useful). Because the host uses the library items directly and restores the
hat/effect/forbid gate in a `DanmakuUseEvent` listener, this is now required rather than optional.

#### 5.2.7 No invul-frame constant exposure

Because the 5-tick default is accepted (§5.2.2), do not add a config/hook for the invul-frame
constant. If a future consumer needs a different value, revisit this then.

### 5.3 Host-only work — do **not** add to the library

| Behaviour | Where it stays | Why |
|---|---|---|
| Graze resource/power/bomb, sessions, weak/invul, `performErase`, `DanmakuLastHitEvent` | `GrazeCapability` | game-specific progression |
| `YHAttributes` (`HITBOX`, power/resource) | host | content-specific attributes |
| Hat/effect gate, hat cooldown halving, `TouhouHatItem.modifyDamageType` | host `DanmakuUseEvent`/`DanmakuDamageEvent` listeners | content-specific equipment |
| `ShooterEntity`, `ShooterData`, `ShooterRenderer`, `prepareShooter` | host | no library equivalent; a shooter is host content |
| Boss combat progress, spell-card orchestration, erase-on-miss, danmaku healing | `YoukaiEntity` | boss-specific |
| `TargetTracker`, preset spell items/spells | host | content |
| `YHModConfig` values not covered by `DanmakuConfig` (heal, percentage damage, graze effectiveness, etc.) | host config | host balance |
| `DanmakuLastHitEvent` | host event | host progression |
| `YHDanmaku.TAB` and creative-tab contents | host | mod presentation |

### 5.4 Priority order for library work

1. `GrazeHelper` handler + `DanmakuGrazeEvent` (blocks graze, hitbox, forbid).
2. `sendErasure` override (blocks spell erase sync).
3. `MoverOwner` generalisation (blocks `ShooterEntity`).
4. Spell-item target hook (`DanmakuTargetEvent`; blocks host fallback target/session).
5. `DanmakuUseEvent.getHand()` (required for the event-only item strategy).
6. No pre-hurt event — the host accepts the library's 5-tick invul default (§5.2.2).

---

## 6. Risks and resolved decisions

| Risk | Detail | Mitigation |
|---|---|---|
| Registry ID break | Every bullet/laser/entity/particle/damage ID moves to `danmaku_api:` | Ship `MissingMappingsEvent` remaps + compatibility tags/JSON (§4.6 step 8) |
| Old worlds | `youkaishomecoming:*_danmaku` items and `item_danmaku` entities become unknown | Data-fix remaps for items/entities/particles + compat damage-type JSON (§4.6 step 8) |
| `ShooterEntity` + `MoverInfo` | `ShooterEntity` is not `IDanmakuEntity` | Generalize `MoverOwner` in the library and make `IDanmakuEntity extend MoverOwner` (§5.2.4) |
| `SpellContainer` token namespace | `youkaishomecoming:spellcards` → `danmaku_api:spellcards` | **Accepted:** active spells are short-lived; a token under the old key is simply not resumed after the update. No NBT migration. |
| `GrazeHelper` stubs | No graze/hitbox/forbid by default | Implemented: `YHGrazeHandler` installed in the mod constructor (§5.2.1). The host must not post its own `DanmakuGrazeEvent` from the handler. |
| `sendErasure` no-op | Erasure packets stop | Implement §5.2.3 |
| `CardHolder` extras | `prepareShooter`/`targetEntity`/`getDamage` no longer on the interface | Host `YHCardHolder` subinterface |
| Forge/L2 version skew | Host Forge `47.1.3`, libs built against `47.4.28`; L2 bump | Test on `47.4.28`; bump if needed |
| Duplicate mixins | Host `api.*` accessors duplicate FPA mixins | Remove host entries |
| Duplicate config | Host `SpellCircleConfig` vs `FastProjectileAPI.SPELL` | Remove host config entry |
| Duplicate render registration | Host `ProjectileRenderHelper.setup`/deco/particle vs `DanmakuClient` | Remove host registration |
| `IYoukaiEntity` semantics | `isTarget` must match old `targets.contains(player)` | Implement exactly; test hitbox inflation |
| `HITBOX` sign | Host attribute is negative; lib expects positive shrink | Return `-attributeValue` |
| Custom spell lang keys | `youkaishomecoming.custom_spell.*` → `danmaku_api.custom_spell.*` | Delete host keys; update editor/screen |
| Creative tab | Lib items removed from `SEARCH` | Add explicitly to host tab |
| Datagen order | `DanmakuAPI` generates its own tags/lang/damage types | Do not duplicate in host datagen; run `runData` for both mods |
| `ItemSpell` signature | `Player` → `LivingEntity` | Widen host preset spells; compile-driven |

Resolved decisions:

1. **`MoverOwner`** — generalize it in the library: add `MoverOwner`, make `IDanmakuEntity extend
   MoverOwner`, and store `MoverOwner` in `MoverInfo`. No host adapter or parallel mover path.
2. **Invul frames** — accept the library's fixed 5-tick same-direct-entity check. Retire
   `invulFrameForDanmaku`; no pre-hurt event. Percentage floor stays on `LivingDamageEvent`, graze
   erase stays in `danmakuHitTarget`/`GrazeCapability`.
3. **`GrazeHelper`** — handler object (`GrazeHandler`) for hot paths (`graze`, `hitBoxShrink`,
   `forbidDanmaku`, global timers), plus keep `DanmakuGrazeEvent` as a cancelable content event.
4. **Items** — use library `DanmakuItem`/`LaserItem` directly and restore the hat/effect gate and
   cooldown in a `DanmakuUseEvent` listener, scoped to `danmaku_api:` items so other mods' danmaku
   is not restricted. Add `DanmakuUseEvent.getHand()`. No host item subclasses unless a different
   spawn path is later required.
5. **Registry IDs** — ship a data fix: `MissingMappingsEvent` remaps for items/entities/particles,
   compatibility damage-type JSON + tags, and legacy `youkaishomecoming:` alias tags.

---

## 7. Verification checklist

Legend: `[x]` verified in this port; `[ ]` still needs an in-game check.

Build/compile:

- [x] `./gradlew compileJava` with the two libs on the classpath.
- [x] `./gradlew runData` produces `danmaku_api` tags/lang/damage types and no duplicate host keys.
- [x] `./gradlew build` produces a jar with `META-INF/jarjar/danmaku_api` and
  `fast_projectile_api`.
- [x] GensokyoLegacy still builds and embeds `danmaku_api-3.0.6.1+1.20.1`.
- [x] No `dev.xkmc.fastprojectileapi.render.core|type|virtual` imports remain.
- [x] No `IYHDanmaku`, `YHBaseDanmakuEntity`, `YHBaseLaserEntity`, host `ItemDanmakuEntity`/
  `ItemLaserEntity` references remain.
- [x] `youkaishomecoming.mixins.json` no longer lists `api.*`.
- [x] No host registration of `DanmakuToClientPacket`/`EraseDanmakuToClient`/`DanmakuPoof`.
- [x] Host `YHModConfig` no longer declares danmaku/laser/spell cooldowns, laser duration,
  custom-spell limits, or `invulFrameForDanmaku`; the library config owns them.

Runtime — danmaku:

- [x] Player throws a bullet and a laser; they render and damage.
- [x] Hat colour halves cooldown; hat/effect gate blocks use of preset `danmaku_api:` bullets/
  lasers when not a character.
- [ ] Danmaku items from other mods (e.g. GensokyoLegacy's coin/dagger/trident) are not blocked by
  the hat/effect gate.
- [ ] `forbidDanmaku` blocks use during invul/weak.
- [x] Graze increments power; graze event cancels correctly (the host must not post a second
  `DanmakuGrazeEvent` from its handler; only the library event remains).
- [x] Hitbox shrink matches the `HITBOX` attribute.
- [ ] Boss danmaku targets only valid targets; friendly danmaku renders faded for the target player.
- [ ] Danmaku percentage floor applies.
- [ ] Hat/abyssal damage source rewrite works (`ReimuHairbandItem`, `YukariSpell`, `ReimuSpell`).

Runtime — spells:

- [ ] Preset spell items cast, consume ammo, apply cooldown, require target.
- [ ] Custom spell editor opens; ring/homing costs use `DanmakuConfig.SERVER`.
- [ ] `SpellContainer.clear` erases active danmaku on death/logout (requires §5.2.3).
- [ ] Spell circle config loads from `fast_projectile_api` (`spell`), not `youkaishomecoming`.
- [ ] `ShooterEntity` spawns, ticks its spell card, renders its circle, and moves.

Runtime — integration:

- [ ] `YoukaiEntity` implements `IYoukaiEntity`; `isTarget`/`getBoundingBoxForDanmaku` behave like
  the old `targets.contains(player)`.
- [ ] Boss combat progress, erase-on-miss, and healing still work.
- [ ] Graze sessions start/stop; `DanmakuLastHitEvent` fires.
- [ ] Host legacy `youkaishomecoming:danmaku`/`abyssal_danmaku` damage types still resolve, are in
  the `danmaku_api:danmaku` tag, and `koishi`/`rumia` still work.
- [ ] A world saved on the current build remaps old bullet/laser stacks, `item_danmaku`/
  `item_laser` entities, and `danmaku_poof` particles to `danmaku_api:` without unknown-ID spam.
- [x] Legacy `youkaishomecoming:danmaku/<type>` and `laser/<type>` tags resolve to lib items.
- [x] Creative tab shows all lib bullets/lasers/custom spells.
- [x] JEI/recipe/loot/advancement references resolve to `danmaku_api:` items.
- [ ] Client starts with no duplicate render-cache or particle-provider errors.
- [ ] Dedicated server starts with no missing mixin/config errors.
