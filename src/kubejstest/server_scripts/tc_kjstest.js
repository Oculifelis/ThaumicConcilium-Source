// runServer -Pkubejstest copies this into run/server/kubejs/server_scripts. It adds and removes Concilium recipes
// through the typed builders, changes a tag, two data maps and a research entry, checks each on the live server,
// logs TCKJS lines and stops the server.
const TCDataMaps = Java.loadClass('com.thaumaturgicconcilium.TCDataMaps')
const IResearchEntry = Java.loadClass('com.leclowndu93150.thaumaturge.api.research.IResearchEntry')
const Registries = Java.loadClass('net.minecraft.core.registries.Registries')
const BuiltInRegistries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
const ResourceKey = Java.loadClass('net.minecraft.resources.ResourceKey')
const Identifier = Java.loadClass('net.minecraft.resources.Identifier')
const TagKey = Java.loadClass('net.minecraft.tags.TagKey')

ServerEvents.generateData('after_mods', event => {
  event.json('thaumaturgicconcilium:data_maps/item/polishment', {
    values: { 'minecraft:stick': { aspect: 'thaumaturge:ordo', amount: 12 } }
  })
  event.json('thaumaturgicconcilium:data_maps/entity_type/spawn_replacement', {
    values: { 'minecraft:husk': { entity: 'thaumaturgicconcilium:mad_thaumaturge', chance: 0.5 } }
  })
})

// Research entries replace whole files, so they go in the 'last' pack, after every mod's own data
ServerEvents.generateData('last', event => {
  event.json('thaumaturgicconcilium:thaumaturge/research_entry/ancient_stone', {
    category: 'thaumaturgicconcilium:concilium',
    name: 'research.thaumaturgicconcilium.ancient_stone.title',
    parents: ['thaumaturgicconcilium:crimson_heraldry'],
    column: -18,
    row: -8,
    icons: ['thaumaturge:stone_ancient'],
    stages: [
      { text: 'research.thaumaturgicconcilium.ancient_stone.stage_0',
        required_knowledge: [{ type: 'theory', category: 'thaumaturge:alchemy', amount: 2 }] },
      { text: 'research.thaumaturgicconcilium.ancient_stone.stage_1',
        recipes: ['thaumaturgicconcilium:crucible/stone_ancient', 'thaumaturgicconcilium:arcane/stone_ancient_glyphed'] }
    ],
    note_aspects: [{ aspect: 'thaumaturge:terra', amount: 2 }],
    complexity: 3
  })
})

ServerEvents.recipes(event => {
  const tc = event.recipes.thaumaturgicconcilium
  event.remove({ id: 'thaumaturgicconcilium:smithing/crimson_tower_shield' })
  tc.research_smithing('thaumaturgicconcilium:crimson_tower_shield', 'thaumaturgicconcilium:crimson_cult_shield',
    'minecraft:diamond', 'thaumaturge:crimson_rites').id('tckjs:tower_shield')
  tc.infusion_enchanting('minecraft:mending', '#minecraft:enchantable/durability',
    ['minecraft:enchanted_book', 'minecraft:diamond'], { ignis: 40, ordo: 20 })
    .instability(4).id('tckjs:mending')
  tc.infusion_enchanting('minecraft:unbreaking', '#minecraft:enchantable/durability',
    ['minecraft:enchanted_book'], [['terra', 10]], 'thaumaturgicconcilium:beheading_infusion')
    .excludeVisGear(true).id('tckjs:unbreaking')
  tc.xylography().id('tckjs:xylography')
})

ServerEvents.tags('item', event => {
  event.add('thaumaturgicconcilium:imp_offerings', 'thaumaturgicconcilium:nether_membrane')
})

let fails = 0
function check(ok, what) {
  if (!ok) fails++
  console.info('TCKJS ' + (ok ? 'PASS ' : 'FAIL ') + what)
}

function recipe(server, id) {
  let r = server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id)))
  return r.isPresent() ? r.get().value() : null
}

ServerEvents.loaded(event => {
  try {
    let server = event.server
    check(recipe(server, 'thaumaturgicconcilium:smithing/crimson_tower_shield') == null, 'the shipped crimson tower shield smithing recipe is removed')
    let shield = recipe(server, 'tckjs:tower_shield')
    check(shield != null && shield.researchGate().isPresent(), 'a script research_smithing recipe is added with its research gate')
    let mending = recipe(server, 'tckjs:mending')
    check(mending != null && mending.aspects().size() == 2 && mending.instability() == 4 && !mending.research().isPresent() && !mending.excludeVisGear(),
      'a script infusion_enchanting recipe is added (aspects, instability, no research)')
    let unbreaking = recipe(server, 'tckjs:unbreaking')
    check(unbreaking != null && unbreaking.research().isPresent() && unbreaking.excludeVisGear() && unbreaking.instability() == 2,
      'a script infusion_enchanting recipe with research and exclude_vis_gear is added')
    check(recipe(server, 'tckjs:xylography') != null, 'a script xylography recipe is added')
    check(recipe(server, 'thaumaturgicconcilium:infusion_enchanting/beheading') != null, 'other Concilium recipes are untouched')

    let tag = TagKey.create(Registries.ITEM, Identifier.parse('thaumaturgicconcilium:imp_offerings'))
    check(Item.of('thaumaturgicconcilium:nether_membrane')['is(net.minecraft.tags.TagKey)'](tag), 'a script adds the nether membrane to imp offerings')
    check(Item.of('minecraft:ghast_tear')['is(net.minecraft.tags.TagKey)'](tag), 'the shipped imp offerings are kept')

    let stick = BuiltInRegistries.ITEM.wrapAsHolder(BuiltInRegistries.ITEM.getValue(Identifier.parse('minecraft:stick'))).getData(TCDataMaps.POLISHMENT)
    check(stick != null && stick.amount() == 12, 'a script adds a polishment entry for the stick')
    let belt = BuiltInRegistries.ITEM.wrapAsHolder(BuiltInRegistries.ITEM.getValue(Identifier.parse('thaumaturgicconcilium:tight_belt'))).getData(TCDataMaps.POLISHMENT)
    check(belt != null && belt.amount() == 32, 'the shipped polishment entries still apply')
    let husk = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse('minecraft:husk'))).getData(TCDataMaps.SPAWN_REPLACEMENT)
    check(husk != null && husk.chance() == 0.5, 'a script adds a spawn replacement for the husk')

    let entry = server.registryAccess().lookupOrThrow(IResearchEntry.REGISTRY_KEY).getValue(Identifier.parse('thaumaturgicconcilium:ancient_stone'))
    check(entry != null && entry.complexity() == 3, 'a script replaces the ancient stone research (complexity ' + (entry == null ? 'none' : entry.complexity()) + ')')
  } catch (e) {
    check(false, 'script threw: ' + e)
  }
  console.info('TCKJS RESULT ' + (fails == 0 ? 'PASS' : 'FAIL ' + fails))
  event.server.halt(false)
})
