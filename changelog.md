Features
- Datapacks can link an item to a fluid for filters, so fluids without a bucket (for example the cheeses of Brewin' and Chewin') can be chosen in Smart Fluid Pipes, Fluid Gauges and every other fluid filter ([#28](https://github.com/LIUKRAST/Deployer/issues/28)). Each link is a file `data/<namespace>/deployer/fluid_association/<name>.json`:
  `{ "item": "brewinandchewin:unripe_flaxen_cheese_wheel", "fluid": "brewinandchewin:flaxen_cheese" }`
  The item is only used as a filter: nothing is drained or filled. Items that already contain a fluid keep it, and links to items or fluids that are not installed are skipped. Changes apply when the world is loaded again, not with `/reload`
