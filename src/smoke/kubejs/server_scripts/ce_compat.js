// The KubeJS compatibility run's server script (gradle/compat-rows.gradle puts it in the run's game folder).
// CompatScriptGameTests reads what it marks on the "ce_compat" scoreboard and the recipes it adds.
let mark = (server, name) => server.runCommandSilent(`scoreboard players set ${name} ce_compat 1`)

ServerEvents.loaded(event => {
  event.server.runCommandSilent('scoreboard objectives add ce_compat dummy')
  mark(event.server, 'loaded')
})

CreateEnginesEvents.stateChanged(event => {
  if (event.to != 'running') return
  let here = `${event.pos.x}_${event.pos.y}_${event.pos.z}`
  mark(event.level.server, `running_${here}`)
  let view = CreateEngines.engineAt(event.level, event.pos)
  if (view != null && String(view.status()).toLowerCase() == 'running') mark(event.level.server, `view_${here}`)
})

ServerEvents.recipes(event => {
  // A feed no recipe of this mod takes, so the trial recipes change nothing else in the run
  let recipe = amount => ({
    feed: { fluid: 'create:chocolate', amount: 1000 },
    product: { id: 'create_engines:diesel', amount: amount },
    heat: 'heated',
    speed: 1.0
  })

  event.custom(Object.assign({ type: 'create_engines:refining' }, recipe(100))).id('kubejs:ce_compat_custom')

  // This mod ships no recipe schema, so the builder by name takes the whole recipe as one object
  event.recipes.create_engines.refining(recipe(101)).id('kubejs:ce_compat_named')
})
