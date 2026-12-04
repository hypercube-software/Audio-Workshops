#import "../common/settings.typ": *

#chapter("Triple", l: "triple")
#index("Sectioning")

A *Triple* is a program whose layers are grouped by 3 consecutive V.A.S.T. layers. It is not a separate object type: the 3 parts are normal `LAYER`, `CALVIN` and `HOBBES` segments, marked by a field of the layer.

== The marker

The `LAYER` segment carries `vRange` at offset 6:

$ "vRange" = "vMax" (3 bits) + "vMin" (3 bits) + "vRfu" (2 bits) $

For a Triple, the 2 bits `vRfu` carry the part number:

#figure(
  table(
    align: left,
    columns: (auto, auto, auto),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*`vRange`*], [*`vRfu`*], [*Part*]),
    [`0x00`], [0], [Normal layer],
    [`0x40`], [1], [Part 1],
    [`0x80`], [2], [Part 2],
    [`0xC0`], [3], [Part 3],
  ),
  caption: [The part number of a Triple],
)

The bits `vMax` and `vMin` stay at 0: the 3 parts are not velocity layers, they play together.

== Detection

A program is a Triple when at least one layer has `vRange & 0xC0 != 0`. The 3 parts of a group are consecutive and appear in the order `0x40`, `0x80`, `0xC0`. `numLayers` is a multiple of 3.

The detection is positional: the 3 layers form the group and the marker confirms the part. A parser that finds a partial group (`numLayers % 3 != 0`) has no complete Triple.

== A part

Each part is a normal layer. Its segments are:
- `LAYER`,
- `ASR1`, `ASR2`, `FCN1`, `FCN2`, `LFO1`, `LFO2`, `FCN3`, `FCN4`,
- `ENC`, `ATK`, `ENV1`, `ENV2`, `ENV3`,
- `CALVIN`,
- `HOBBES1` to `HOBBES4`.

The serialization is sparse: a missing segment takes its default value, so the 3 parts can carry different segments.

`CALVIN.keymap` gives the key map of the part and `CALVIN.alg` its algorithm. A part can have `keymap = 0`: the algorithm and the `HOBBES` parameters then define the sound processing.

== The reference program

Program #739 `Default Triple` is the model of the 3 parts:

#figure(
  table(
    align: left,
    columns: (auto, auto, auto),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Part*], [*Key map*], [*Algorithm*]),
    [1], [152], [33],
    [2], [199], [81],
    [3], [152], [101],
  ),
  caption: [The 3 parts of `Default Triple`],
)

The creation of a Triple initializes the 3 layers from this model.

== The unit of edition

The Triple is edited as one group. The operations act on the 3 layers:
- *create* a normal layer or a Triple; a Triple needs 3 free layers,
- *delete* the Triple, with a confirmation that names the first and last layer,
- *duplicate* the Triple,
- *import* a Triple,
- *display* `[Triple]` for the program and `[Triple, layer d of 3]` for each part.

The layers of a Triple are always consecutive.

== Format and runtime

- The Triple programs are stored in format 5.
- Format 5 is the runtime and edit format of the K2600: the migration accepts formats 2 to 5 and writes 5 for every program.
- Format 5 is therefore not a synonym of Triple. The marker is `vRange & 0xC0 != 0`.
- At runtime the 3 layers are allocated as normal layers: the group adds neither a voice nor a separate engine.

== Rules for a parser

- Read `numLayers`; when it is not a multiple of 3, there is no complete Triple.
- For each group of 3 layers, read `LAYER.vRange` at offset 6.
- A group is a Triple when `vRange & 0xC0 != 0`; the parts must be `0x40`, `0x80` and `0xC0` in that order.
- The grouping is positional: the 3 consecutive layers form the group and the marker confirms the part.
- Never deduce a Triple from `fmt` alone.
