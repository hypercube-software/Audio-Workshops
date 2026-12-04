#import "../common/settings.typ": *

#chapter("Setups", l: "setups")
#index("Sectioning")

A setup (`SETUP_2`, type 137) groups programs, MIDI channels and controller assignments. It replaces the K2000 setup (`SETUP`, type 135), whose flat structure of 3 zones does not apply to the K2500 and the K2600.

== Structure

#stack(
  dir: ttb,
  spacing: 2pt,

  binary_block("setb common", "32 bytes", rgb("#e1f5fe")),
  binary_block("ribbon[4]", "8 bytes", rgb("#f3e5f5")),
  binary_block("arpb", "26 bytes", rgb("#fff8e1")),
  binary_block("zone[1..8]", "N bytes", rgb("#e8f5e9")),
  binary_block("fxrtb", "200 bytes", rgb("#fce4ec")),
)

The number of zones is at *offset 5* of `setb`, from 1 to 8. The 99 setups of the factory bank use 8 zones in 33 cases.

== The common block

#figure(
  table(
    align: left,
    columns: (auto, auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Offset*], [*Size*], [*Field*], [*Role*]),
    [0], [1], [`effect`], [Legacy Digitech effect],
    [1], [1], [`wetMix`], [Wet/dry mix, 0 to 100],
    [2], [2], [`song`], [Song ID, 0 when there is none],
    [4], [1], [`flags`], [`songPlay` (bit 0), `largeRibbon` (bit 1), reserved],
    [5], [1], [`numZones`], [Number of zones, 1 to 8],
    [6], [2], [`fxStudio`], [Object ID of the `STUDIO`],
    [8], [1], [`muteOp`], [Mute mode],
    [9], [1], [`flags2`], [`sync` (bit 0), reserved],
    [10], [6], [`rfu2`], [Reserved],
    [16], [16], [`rfu3`], [Reserved],
  ),
  caption: [Setup common block (`setb`)],
)

== The zones

A zone is 194 bytes in memory:

#figure(
  table(
    align: left,
    columns: (auto, auto),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Part*], [*Size*]),
    [Header], [34 bytes],
    [`switchb[10]`], [10 × 4 = 40 bytes],
    [`controlb[20]`], [20 × 6 = 120 bytes],
  ),
  caption: [The 3 parts of a zone],
)

=== Zone header

#figure(
  table(
    align: left,
    columns: (auto, auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Offset*], [*Size*], [*Field*], [*Role*]),
    [0], [1], [`dest`], [Destination, 0 for the local engine],
    [1], [1], [`chan`], [MIDI channel, from 1],
    [2], [2], [`lprog`], [Object ID of the `PROGRAM`],
    [4], [2], [`xbank`], [External bank],
    [6], [1], [`xprog`], [External program],
    [7], [1], [`flags`], [`bankMode` (3 bits), `status` (3 bits), `arp` (1 bit), `pchg` (1 bit)],
    [8], [1], [`bendr`], [Bend range],
    [9], [1], [`bendFine`], [Fine bend range],
    [10], [1], [`auxBend1`], [Auxiliary bend 1],
    [11], [1], [`aux1Up`], [Auxiliary bend 1 up],
    [12], [1], [`aux1Down`], [Auxiliary bend 1 down],
    [13], [1], [`auxBend2`], [Auxiliary bend 2],
    [14], [1], [`aux2Range`], [Auxiliary bend 2 range],
    [15], [1], [`loKey`], [Low key],
    [16], [1], [`hiKey`], [High key],
    [17], [1], [`trans`], [Transpose],
    [18], [1], [`loVel`], [Low velocity],
    [19], [1], [`hiVel`], [High velocity],
    [20], [1], [`velScale`], [Velocity scale],
    [21], [1], [`noteMap`], [`noteMap` (4 bits), `velCurve` (4 bits)],
    [22], [1], [`velOff`], [Velocity offset],
    [23], [1], [`entryVol`], [Entry volume],
    [24], [1], [`exitVol`], [Exit volume],
    [25], [1], [`entryPan`], [Entry pan],
    [26], [1], [`exitPan`], [Exit pan],
    [27], [1], [`output`], [Output pair],
    [28], [2], [`rfu4`], [Reserved],
    [30], [2], [`rfu5`], [Reserved],
    [32], [2], [`rfu6`], [Reserved],
  ),
  caption: [Zone header (`zone2`)],
)

`lprog` is a reference to a `PROGRAM` object, not a program change number. On the factory bank, all the 466 zone
program IDs resolve to a program, or are 0 or `0xFFFF`.

=== Switches and controls

The 2 lists of a zone are *compressed* in the stored object. An empty slot is a single byte `0x80`; an active slot is longer:
- `switchb` slot: 1 byte when empty, 4 bytes when active,
- `controlb` slot: 1 byte when empty, 6 bytes when active.

A parser therefore reads the 10 then the 20 slots one byte at a time, and advances by 1, 4 or 6 according to the first byte. It never skips 40 or 120 bytes.

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Offset*], [*Field*], [*Role*]),
    [0], [`ctl`], [Control source],
    [1], [`flags`], [`type` (2 bits), `entryState` (2 bits), `exitState` (2 bits), reserved (2 bits)],
    [2], [`onVal`], [Value that closes the switch],
    [3], [`offVal`], [Value that opens the switch],
  ),
  caption: [Active `switchb` slot],
)

For a note source, `onVal` and `offVal` are the note-on and note-off velocities.

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Offset*], [*Field*], [*Role*]),
    [0], [`ctl`], [Control source],
    [1], [`scale`], [Scale, 100 for 100 %],
    [2], [`offset`], [Offset],
    [3], [`curve`], [Curve, 0 for linear],
    [4], [`entryVal`], [Value at entry],
    [5], [`exitVal`], [Value at exit],
  ),
  caption: [Active `controlb` slot],
)

The `ctl` byte uses the control source table of the K2600. The first values are `00` None, `01` OFF, `02` ON, `06` MWheel, `0B` Volume, `0C` Balance, `0D` Pan, `14` Sustain, `15` SostPd, `17` FrezPd, `18` to `1B` Ctl E to Ctl H, `1C` PWheel, `20` BPPress and `21` AttVel.

== The effect block

The setup ends with `fxrtb`, which is serialized with the tag `0x68` (`FX_ROOT`) followed by zero or more `FX_PART` (`0x69`) segments. In memory it is 200 bytes:

#figure(
  table(
    align: left,
    columns: (auto, auto),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Part*], [*Size*]),
    [`FX_ROOT` header], [8 bytes],
    [`patch[18]`], [18 × 8 = 144 bytes],
    [`asr1`, `asr2`], [2 × 8 = 16 bytes],
    [`fcn1`, `fcn2`], [2 × 4 = 8 bytes],
    [`lfo1`, `lfo2`], [2 × 8 = 16 bytes],
    [`fcn3`, `fcn4`], [2 × 4 = 8 bytes],
  ),
  caption: [The parts of `fxrtb`],
)

The `studio` field of `FX_ROOT` names a `STUDIO` object. The 18 `patch` entries are the `FX_PART` segments; their `num` field gives the slot.
