Features
- Connections between gauges and Redstone Links can carry the signal strength, from 0 to 15, instead of only on or off ([#38](https://github.com/LIUKRAST/Deployer/issues/38)). Use a Wrench on the connection to switch between Redstone and Numbers. It works both ways, Factory Gauges included
- Same for two Redstone Links connected with the Connection Brush. New connections start on Redstone, which now sends the full signal: switch to Numbers to keep the strength. The ones you already have keep the strength and show up as Numbers
- Gauges that only work with numbers can now be connected to Redstone Links

Fixes
- Fixed a crash while drawing fluid pipes when the server config is not loaded ([#39](https://github.com/LIUKRAST/Deployer/issues/39))
- Fixed the Delivery Hatch of Create Systems keeping the items instead of giving them to the player who ordered them ([#37](https://github.com/LIUKRAST/Deployer/issues/37))
- Updated the Simplified Chinese translation, thanks to ChuijkYahus
