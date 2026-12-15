Features
- Datapacks can link an item to a fluid for filters, so fluids without a bucket (for example the cheeses of Brewin' and Chewin') can be chosen in Smart Fluid Pipes, Fluid Gauges and every other fluid filter ([#28](https://github.com/LIUKRAST/Deployer/issues/28)). Each link is a file `data/<namespace>/deployer/fluid_association/<name>.json`:
  `{ "item": "brewinandchewin:unripe_flaxen_cheese_wheel", "fluid": "brewinandchewin:flaxen_cheese" }`
  The item is only used as a filter: nothing is drained or filled. Items that already contain a fluid keep it, and links to items or fluids that are not installed are skipped. Changes apply when the world is loaded again, not with `/reload`
- Table Cloth shops sell fluids, energy and any other stock type added with Deployer, alone or together with items. Order them in the Stock Keeper's tabs while holding a Table Cloth (or a Shelf from Create: Tradeworks): the shop shows a package of each, the Stock Keeper checks their stock and sends them when the shopping list is paid, still with items as the price. Shopping lists and encoded Table Cloths and Redstone Requesters list them in their tooltips ([Repackaged#47](https://github.com/LIUKRAST/Repackaged/issues/47))
- API: `PanelRelay`, for panels that only pass a connection on, such as a panel that carries a connection around a corner. A connection that starts at a relay is read from the panel that feeds the relay, so every gauge, Create's Factory Gauges included, sees the real source with its item, network and values
- API: `StockInventoryType#createDisplayStack` (the item shown for a value in the world, by default a package of the type) and `StockInventoryType#describe` (the name and amount shown in tooltips)

Fixes
- Forge 1.20.1: the game could not start with Deployer outside the development environment, because two mixins looked for `ItemStack#getItem` by its development name ([Repackaged#54](https://github.com/LIUKRAST/Repackaged/issues/54))
- Gauges no longer look dark in Ponder scenes, Create's Factory Gauges included
