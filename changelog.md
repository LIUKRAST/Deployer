Fixes
- Moving a custom gauge (for example a Fluid Gauge from Repackaged) left a disabled copy of it in its old slot, and a normal gauge placed there later became that custom gauge ([Repackaged#52](https://github.com/LIUKRAST/Repackaged/issues/52)). Slots already affected in existing worlds are fixed when a normal gauge is placed in them
- Clients kept showing a custom gauge in a slot that the server had turned back into a normal one
