Features
- Gauges can be named: click the title at the top of a gauge menu and type a name. The name shows when looking at the gauge and in the menu of every gauge it feeds ([Extra Gauges#82](https://github.com/LIUKRAST/CreateExtraGauges/issues/82))
- A new button in gauge menus lists the inputs of the gauge, by name and connection type, with a button to disconnect each one ([Extra Gauges#82](https://github.com/LIUKRAST/CreateExtraGauges/issues/82))
- Looking at a gauge shows its name and its main setting, such as the mode of an option gauge
- API: `PanelRelay`, for panels that only pass a connection on, such as a panel that carries a connection around a corner. A connection that starts at a relay is read from the panel that feeds the relay, so every gauge, Create's Factory Gauges included, sees the real source with its item, network and values
- API: `LinkedPositions`, to move the positions a block entity stores for its gauge connections when it is saved to a schematic
- API: `AbstractPanelBehaviour#getCustomName`, `#setCustomName`, `#hasCustomName`, `#getPanelName` and `#addHoverInformation`, to add lines to the tooltip shown when looking at a gauge, and `ScrollPanelBehaviour#hasValueBox`, to hide the value box of a scroll gauge

Fixes
- Gauges no longer look dark in Ponder scenes, Create's Factory Gauges included
- Create: FluidLogistics gauges drop and pick their own item instead of a Factory Gauge, and no longer conflict with Deployer when picking a gauge ([#30](https://github.com/LIUKRAST/Deployer/issues/30))
- Gauge connections are kept when copying a build with a schematic, rotated and mirrored with it, both with the Schematicannon and with creative placing. Connections to gauges outside the schematic are left out. Schematics made before this version place gauges without connections
