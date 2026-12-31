# CC: Parking

Barriers, ticket dispensers, payment stations and exit stations. Pay for parking in emeralds.
Optional CC: Tweaked integration.

| Minecraft | Loader | Java | Project folder | Jar |
|---|---|---|---|---|
| 1.20.1 | Fabric | 17 | `mc1.20.1/fabric` | `ccparking-fabric-1.20.1-1.3.0.jar` |
| 1.20.4 | Fabric | 17 | `mc1.20.4/fabric` | `ccparking-fabric-1.20.4-1.3.0.jar` |
| 1.21.1 | Fabric | 21 | `mc1.21.1/fabric` | `ccparking-fabric-1.21.1-1.3.0.jar` |
| 1.21.1 | NeoForge | 21 | `mc1.21.1/neoforge` | `ccparking-neoforge-1.21.1-1.3.0.jar` |

> **Status: not compiled or tested.** Version 1.3.0 was written without access to Mojang, Fabric,
> NeoForge or Maven servers, so no build has ever been run. Expect a few compile errors on the
> first `./gradlew build`, mostly where an API name differs in one Minecraft version. See
> "If the build fails" below.

## Build the jars

You need JDK 21 to run Gradle (the 1.20.x jars are still built for Java 17).

```
./gradlew build                  # all four
./gradlew :fabric-1.21.1:build   # one of them
./gradlew :neoforge-1.21.1:runClient
```

Jars appear in each project's `build/libs/`. Use the one without `-sources` or `-dev`.

## How the project is laid out

All game code uses Mojang's official names, so one source tree serves both loaders. Each jar is
built by compiling several folders together:

| Folder | Holds | Used by |
|---|---|---|
| `shared/` | Everything that is the same on every version: blocks, menus, screens, ticket and fee logic, CC peripherals, textures, models, lang | all four |
| `shared-fabric/` | Fabric entry points, CC registration through `PeripheralLookup` | the three Fabric builds |
| `mc1.20.1/common/`, `mc1.20.4/common/`, `mc1.21.1/common/` | The small parts that changed between versions (see below) and that version's data pack (recipes, loot, tags) | that version |
| `mcX/fabric/`, `mc1.21.1/neoforge/` | Loader specific: networking, `fabric.mod.json` / `neoforge.mods.toml`, build file | that loader |

The loader never leaks into `shared/`: it talks to a `Platform` interface (register, mod list,
config folder) that each loader implements.

What differs per version, and where it is hidden:

- `compat/Compat`: how to make an id and read or write a ticket's data (NBT on 1.20.x, a data component on 1.21).
- `block/ModFacingBlock`: right click (`use` against `useWithoutItem`), `playerWillDestroy`'s return type, block codecs, middle-click item.
- `block/ModBlockEntity`: saving, loading and syncing a block entity.
- `item/ParkingTicketItem`: the tooltip method's signature.
- `client/ModScreen`: how the background is drawn.
- 1.21.1 only: `net/SaveSettingsPayload`, the wrench's one packet. On 1.20.x it is a raw buffer in `FabricNetworking`.

To change the textures or models, edit `tools/make_assets.py` and run it; it rewrites `shared/`
and all three data packs.

## If the build fails

The plugin and library versions were chosen from documentation, not from a build. If one cannot
be found, change it here:

- Loom: `build.gradle` (`fabric-loom`, currently `1.9-SNAPSHOT`)
- ModDevGradle: `build.gradle` (`net.neoforged.moddev`, currently `2.0.147`)
- Fabric API, CC: Tweaked, per Fabric project: `mcX/fabric/build.gradle`
- NeoForge and CC: Tweaked: `mc1.21.1/neoforge/build.gradle`. The CC: Tweaked artifact name for NeoForge (`cc-tweaked-1.21.1-forge-api`) is the least certain.
- Loader version: `gradle.properties`

## Setting up a car park

1. **Barrier:** face the direction cars drive and place it on the left side of the lane.
   The arm reaches to the right, 3 blocks long. Sneak + right-click the post with an empty
   hand to change the length (1 to 5).
2. **Ticket Dispenser:** place it at the entrance, within 8 blocks of the entry barrier.
3. **Payment Station:** place it anywhere.
4. **Exit Station:** place it within 8 blocks of the exit barrier.

The dispenser and exit station open the **nearest** barrier, so keep the entry and exit
barriers far enough apart that each machine is closest to its own.

## Using it

| Step | Action |
|---|---|
| Enter | Right-click the dispenser. You get a ticket and the barrier opens. |
| Pay | Right-click the payment station, put in the ticket and emeralds, press **Pay**. |
| Leave | Hold the ticket and right-click the exit station within 3 minutes of paying. |

- The barrier closes 1 second after the lane is clear, or after 15 seconds if nobody passes.
- A redstone signal into the barrier post holds it open.
- Stations only accept tickets from their own lot (see Wrench settings).
- The payment station keeps the emeralds. Its owner (or an operator) collects them with
  sneak + right-click on an empty hand.

## Wrench settings

Right-click a dispenser or station with the **Parking Wrench**. Only the owner (whoever
placed it) or an operator can do this. Press **Save** or Enter to keep changes.

| Setting | Machine | Default |
|---|---|---|
| Lot name | all three | blank |
| Price per minute (emeralds, decimals allowed) | Ticket Dispenser | 0.2 |
| Free minutes | Ticket Dispenser | 0 |
| Minutes to leave after paying | Ticket Dispenser | 3 |

- A payment or exit station accepts a ticket only if the dispenser that issued it has the
  same **lot name** (capitals are ignored) and the same **owner**. All machines you place
  start with a blank name, so they work together until you name them.
- A ticket keeps the prices it was issued with. Changing the dispenser affects new tickets only.
- Each started minute is charged and the total is rounded up to whole emeralds.
  A stay longer than the free minutes is charged from the first minute.

## CC: Tweaked

Install CC: Tweaked for your Minecraft version and the machines become peripherals. Built against 1.120.2 (1.20.1), 1.110.2 (1.20.4) and 1.120.0 (1.21.1).
Put a computer directly against a machine, or connect it with wired modems (try the top or
underside of a machine, since the sides are narrower than a full block).

**Computers can only read until the owner turns on computer control:** right-click a
dispenser or station with the wrench and press the toggle, then Save. For a barrier,
right-click the post with the wrench. Once on, any computer connected to that machine can
control it, so protect your wiring on shared servers.

| Peripheral type | Read | Change (needs computer control) |
|---|---|---|
| `parking_barrier` | `isOpen()`, `isHeldOpen()`, `getArmLength()`, `isControlEnabled()` | `open()`, `close()`, `setHeldOpen(bool)` |
| `parking_dispenser` | `getLotName()`, `getRates()`, `getTicketsIssued()`, `isControlEnabled()` | `setLotName(name)`, `setPricePerMinute(n)`, `setFreeMinutes(n)`, `setMinutesToLeave(n)` |
| `parking_payment` | `getLotName()`, `getStoredEmeralds()`, `getTotalEarned()`, `getPaymentCount()`, `isControlEnabled()` | `setLotName(name)` |
| `parking_exit` | `getLotName()`, `getCarsExited()`, `isControlEnabled()` | `setLotName(name)` |

`close()` returns `false` if the lane is occupied or redstone is holding the arm up. While a
barrier is open or held open, its dispenser and exit station ask drivers to wait.

| Event | Values after the peripheral name |
|---|---|
| `parking_ticket_issued` | lot, ticket number, player |
| `parking_payment` | lot, ticket number, emeralds, player |
| `parking_exit` | lot, ticket number, player |
| `parking_rejected` (exit station) | lot, `"unpaid"` or `"wrong_lot"`, player |
| `parking_barrier` | open (true or false) |

Example programs are in `examples/`: `parking_monitor.lua` (activity log) and
`barrier_control.lua` (keyboard control).

## Server config

`config/ccparking.json` sets the starting values for newly placed dispensers
(`pricePerMinute`, `freeMinutes`, `exitGraceMinutes`) and `maxFee`, the most any ticket
can cost (default 16, limit 64). Restart after editing. If you ran 1.0.0, delete the old
file so a new one is written.

## Recipes

| Block | Rows (top to bottom), `.` is empty |
|---|---|
| Parking Barrier | red dye, white dye, red dye / iron, piston, . / iron, ., . |
| Ticket Dispenser | iron, paper, iron / iron, redstone, iron / iron, iron, iron |
| Payment Station | iron, glass pane, iron / iron, emerald, iron / iron, redstone, iron |
| Exit Station | iron, glass pane, iron / iron, paper, iron / iron, redstone, iron |
| Parking Wrench | iron, ., iron / ., iron, . / ., iron, . |

