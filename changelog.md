Features
- Connection Brush: a new item that connects gauges, links and blocks without opening any menu ([#34](https://github.com/LIUKRAST/Deployer/issues/34)). Click the first one, click along the surface to draw the path, then click the one that receives the connection. Left-click removes the last point, Sneak and right-click stops. The brush splashes and drips paint while you draw
- Links connect directly to each other, without a gauge in between ([#34](https://github.com/LIUKRAST/Deployer/issues/34)): Redstone Links and Display Links of Create, the links of the addons (`AbstractPanelSupportBehaviour`) and, as senders, levers, buttons, signs and clipboards. The signal strength is kept. A Wrench on the line changes what it carries or removes it
- Connections follow the path drawn with the Connection Brush ([#33](https://github.com/LIUKRAST/Deployer/issues/33)). Draw over an existing connection to change only its path; cycle the arrows with a Wrench to go back to the automatic ones

Fixes
- Re-Packagers no longer slow the server down while they wait for the missing packages of a large order
- Loading gauges added by other mods no longer updates them before they are in a world, which crashed their Ponder scenes next to some mods ([CreateExtraGauges#142](https://github.com/LIUKRAST/CreateExtraGauges/issues/142))
- Gauges that refuse a connection now say why, instead of showing "Panels connected" without connecting ([CreateExtraGauges#140](https://github.com/LIUKRAST/CreateExtraGauges/issues/140))
- Connections made before their source had anything to output are drawn in the right color ([CreateExtraGauges#139](https://github.com/LIUKRAST/CreateExtraGauges/issues/139))

API
- `AbstractPanelBehaviour#canConnectToBlock`: whether a panel can be connected to a link or to a block such as a lever
- On the client, `canPoint` and `canBePointed` are called on the right panel: they were swapped
