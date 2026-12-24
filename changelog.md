Fixes
- Re-Packagers no longer slow the server down while they wait for the missing packages of a large order
- Loading gauges added by other mods no longer updates them before they are in a world, which crashed their Ponder scenes next to some mods ([CreateExtraGauges#142](https://github.com/LIUKRAST/CreateExtraGauges/issues/142))
- Gauges that refuse a connection now say why, instead of showing "Panels connected" without connecting ([CreateExtraGauges#140](https://github.com/LIUKRAST/CreateExtraGauges/issues/140))
- Connections made before their source had anything to output are drawn in the right color ([CreateExtraGauges#139](https://github.com/LIUKRAST/CreateExtraGauges/issues/139))

API
- `AbstractPanelBehaviour#canConnectToBlock`: whether a panel can be connected to a link or to a block such as a lever
- On the client, `canPoint` and `canBePointed` are called on the right panel: they were swapped
