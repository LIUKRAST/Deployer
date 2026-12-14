# 1.20.1 Is under development!
Please do not ask for 1.20.1, we are taking our time to *forge* that!

Deployer is a create library for addon-developers to simplify logistics

# Features

## Stock Inventory System
<table>
  <tr>
    <td width="200" valign="top"><img src="images/image_0.png" alt="A basic fluid packaging system implementation"></td>
    <td valign="top">
      Stock Inventory types is a new addition added to follow the 6.0 create update. You can register anything that you want to carry with packages, and deployer will simplify the process. Fluids, Energy, whatever you want!
    </td>
  </tr>
</table>

## Gauge Creation API
<table>
  <tr>
    <td valign="top">
      Deployer provides a comprehensive API for creating custom gauges, evolved from the Extra Gauges addon.
      Deployer handles all the hard part, making it possible for different gauges to stay in the same block!
      <br><br>
      You can handle connections coming in and coming out from the gauge, and handle everything you want!
    </td>
    <td width="200" valign="top"><img src="images/image_1.png" alt="Goggle information displayed for an entity"></td>
  </tr>
</table>

## Extended Goggle Information
<table>
  <tr>
    <td valign="top">
      Create's vanilla goggle overlay system only supports block entities, limiting what information can be displayed when players look at blocks or entities. Deployer extends this functionality through the <code>DeployerGoggleInformation</code> interface, enabling goggle information display for regular blocks without block entities and for entities in the world.
      <br><br>
      It's also possible to register your own goggle information through <code>ClientRegisterHelpers</code>, under your specific conditions
    </td>
    <td width="200" valign="top"><img src="images/image_2.png" alt="Goggle information displayed for an entity"></td>
  </tr>
</table>

## Custom Stock keeper tabs & Redstone requester tabs
<table>
  <tr>
    <td valign="top">
      With deployer you can create custom stock keeper and redstone requester tabs. Creating a tab is not necessarily linked to creating a stock inventory type. You can stor any data inside your tab and use it for whatever you want. We already have some ideas in mind for our mods <strong>Create: Extra Gauges</strong>!
    </td>
    <td width="200" valign="top"><img src="images/image_3.png" alt="Two new tabs created with deployer"></td>
  </tr>
</table>

<table>
  <tr>
    <td width="200" valign="top"><img src="images/image_4.png" alt="Two new tabs added to the redstone requester"></td>
    <td valign="top">
      On the other side, redstone requesters can also have tabs which are specifically intended to order items!
    </td>
  </tr>
</table>

## Fluid associations
Filters find the fluid of an item by emptying it, so fluids without a bucket or bottle cannot be picked in Smart Fluid Pipes, Fluid Gauges and other fluid filters. A datapack can link an item to a fluid, for filters only (nothing is drained or filled), with a file `data/<namespace>/deployer/fluid_association/<name>.json`:
```json
{ "item": "brewinandchewin:unripe_flaxen_cheese_wheel", "fluid": "brewinandchewin:flaxen_cheese" }
```
Items that already contain a fluid keep it. Links to items or fluids that are not installed are skipped. Changes apply when the world is loaded again, not with `/reload`.

## Optimization and fix
We also include a bunch of fixes and optimizations, and we want to focus the second part of this API on that, improving some useless and expensive algorithms that create for some reason has
## Capes
Deployer shows supporter capes. To know which cape to draw, the client sends the UUID of each player whose cape is rendered to `api.liukrast.net`, once per game session, and downloads the cape texture from `liukrast.net`. Nothing is sent from servers.

To turn this off, set `capes = false` in `config/deployer-client.toml`, or disable it from the in-game config screen.
