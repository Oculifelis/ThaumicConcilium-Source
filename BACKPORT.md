# NeoForge 1.21.1 backport

This folder builds Thaumaturgic Concilium 0.7.0 for Minecraft 1.21.1 (NeoForge 21.1, Thaumaturge 1.1.0 for 1.21.1).
It starts from the 26.1.2 code at commit fe90d7d and keeps its content, data and art. The later Witchery imp deal and
the Botania bracelet art are not in this build.

## Cuts and changes

- Ars Magica Legacy, Thaumic Horizons and Gadomancy compat is left out, since those mods have no 1.21.1 build. Of the
  Thaumaturgic Bases compat, only the cult's gunners and the Crimson Raid are ported (Bases 1.21.1 builds them the same
  way); the Casting Bracelets and the Doped Squid are not. Witchery, Neo Vitae and Automagia compat stays. The Drainage Syringe and the seals stay as base content.
- `LegacyIds` is removed. It remapped ids from older 26.1.2 worlds, and no 1.21.1 world has them.
- Armour pieces are `ArmorItem`s on registered armour materials (`TCArmor`) with layer textures in
  `textures/models/armor`, instead of equippable items with equipment assets. The Pontifex robe uses Thaumaturge's robe
  layers.
- Robes are dyed with the vanilla armour dye recipe through the `minecraft:dyeable` tag. The four `dye_pontifex_robe_*`
  recipes are removed. Undyed robes keep the original red through a default dye colour and an item colour handler.
- Item models live in `models/item` with overrides, since 1.21.1 has no `items/` item definitions. Block items point at
  their block model. The Drainage Syringe switches to its filled model through an item property
  (`thaumaturgicconcilium:syringe_filled`). Robe and Destabilized Crystal tints are item and block colour handlers.
- Recipes use 1.21.1 ingredient objects (`{"item": ...}`, `{"tag": ...}`).
- The Causal Bouillon dimension type uses the 1.21.1 fields with End sky effects and a fixed time of 6000. Beds and
  respawn anchors do not work there, as before.
- The Witchery compat pack uses pack format 48.
- Mobs that only spawned outside Peaceful lose that spawn flag, since 1.21.1 has no such entity type setting.
- Lightning bolt particles are sent to each nearby player.
- The Nether Explorer swims in lava through `canDrownInFluidType`.
- The Lithographer drops its contents in `onRemove`.
- Rift render types come from Thaumaturge's flux rift renderer, with the end portal type as a fallback.
- The lesser portal works out Thaumaturge's portal size and frame and queues it through Thaumaturge's occluding effect
  renderer.
- The Solid Void shapes are drawn as end portal cubes.
- The astral hole overlay is a GUI layer.
- The test-only window focus mixin is removed. NeoForge 1.21.1 opens the game window in its early loading screen.

## Merged cult content (Sanguine merge)

The 1.21.1 build carries the same merged cult content as 26.1.2 (branch merge-sanguine): the cultists, shields,
banners, the Bulwark and its red flame cast, the sanitizing soaps, the Crimson tower shield's provoke, one creative tab
and the crimson research background. Behaviour and data match 26.1.2; only these API differences change:

- Licence is LGPL-3.0-or-later, as on 26.1.2.
- Fundamentum is required (`libs/`, see `libs/README.md`). The tower shield's provoke uses its faction API.
- Shields are `ShieldItem`s with a `blocking` item property, since 1.21.1 has no blocks-attacks component. The guard,
  the spikes and the provoke read the shield from the mob's held item, as on 26.1.2.
- The sanitizing soaps keep the `thaumaturgicconcilium:soap` data component. Thaumaturge 1.1.0 has no warp ledger, so
  the wash goes through `WarpHelper.addWarp` and repeats Thaumaturge 1.1.0's own Sanitizing Soap wash.
- 1.21.1 has no entity render states. The vestment and glow layers read what they need from the entity each frame
  (`CultRenderState.of`). The Bulwark widens its own culling box while its flame stream is in the air, since 1.21.1
  culls by the entity's box.
- The Bulwark's cast payload is registered on both sides with a handler the client fills in (`TCCrimson.CAST_HANDLER`).
- The research background mixin targets Thaumaturge 1.1.0's `blitLegacyBackground` and draws our one crimson sheet
  stretched over the whole view, so it never repeats at any zoom.
- The research smithing recipe wraps a vanilla smithing transform recipe with the 1.21.1 recipe API.
- The Caster's Gauntlet cap tint mixin targets `ClientItemModelRegistration.tint` in Caster's Gauntlet 1.3.0.
- The Thaumaturge villager's trades stay in `villager_trade/thaumaturge/<level>/` and are read by `CRTrades`. The
  26.1.2 trade tags are left out, since 1.21.1 has no villager trade registry.
- NeoForge 1.21.1 only loads global loot modifiers named in `data/neoforge/loot_modifiers/global_loot_modifiers.json`,
  so that file lists every file in `loot_modifiers/` (cult materials, regalia, chest and bag loot). Earlier 1.21.1
  builds had no list, so none of those modifiers ran.
- Saved data uses `CompoundTag` through the small `util/ValueInput` and `util/ValueOutput` wrappers.
- New recipes from 26.1.2 go through `tools/to1211.py`; `--check` lists any recipe that differs between the trees.
