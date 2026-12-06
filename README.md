# CC: Parking

A parking system for Minecraft 1.20.4 (Fabric). Requires Fabric API. CC: Tweaked is optional.

**Status:** version 1.2.0 has not yet been compiled against Minecraft or tested in game.

## Build the jar

You need JDK 17 or 21 and an internet connection (the first build downloads Minecraft and Fabric).

    Windows:      gradlew.bat build
    macOS/Linux:  ./gradlew build

The mod is `build/libs/ccparking-1.2.0.jar` (not the `-sources` jar). Put it in your `mods`
folder together with Fabric API for 1.20.4.

No Java installed? Upload this folder to a GitHub repository. The included workflow builds
it, and the jar appears under the Actions tab as a downloadable artifact.

To try it in a development client: `./gradlew runClient`.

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

Install CC: Tweaked for 1.20.4 (built against 1.110.2) and the machines become peripherals.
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
