#import "../common/settings.typ": *

#chapter("KDFX", l: "kdfx")
#index("Sectioning")

KDFX is the effects section of the K2600. It is made of 3 object types:

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Type*], [*Name*], [*Role*]),
    [`0x8C`], [`STUDIO`], [The 4 insert buses, the inputs and the auxiliary preset],
    [`0x8D`], [`KDFX_PRESET`], [An algorithm and its parameter values],
    [`0x8F`], [`KDFX_ALG`], [The algorithm itself: parameters and DSP coefficients],
  ),
  caption: [The 3 KDFX object types],
)

== The studio

A `STUDIO` is 372 bytes: a fixed header of `0x124` bytes, then 4 buses of 20 bytes.

#figure(
  table(
    align: left,
    columns: (auto, auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Offset*], [*Size*], [*Field*], [*Role*]),
    [0], [1], [`version`], [Version],
    [1], [1], [`mixSend`], [Not selectable, 0],
    [2], [2], [`auxFXID`], [Object ID of the auxiliary `KDFX_PRESET`],
    [4], [1], [`auxMixLevel`], [0 to 127],
    [5], [1], [`auxMixBal`], [0 to 127],
    [6], [1], [`mixLevel`], [0 to 127],
    [7], [1], [`mixBal`], [0 to 127],
    [8], [1], [`auxWetDry`], [Auxiliary wet/dry],
    [9], [1], [`auxWetDry2`], [Second auxiliary wet/dry],
    [10], [1], [`auxWetDrySel`], [Selection],
    [11], [1], [`auxWetDrySel2`], [Second selection],
    [12], [20], [`rfu`], [Reserved],
    [32], [4], [`theOutputs`], [Physical outputs],
    [36], [256], [`theInputs`], [8 × `FXInput` of 32 bytes],
    [292], [80], [`theBusses`], [4 × `FXBus` of 20 bytes],
  ),
  caption: [Studio header (`FXStudio`)],
)

=== The inputs

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Offset*], [*Size*], [*Field*]),
    [0], [1], [`version`],
    [1], [1], [`busID`],
    [2], [1], [`mode`], 
    [3], [1], [`useStereo`],
    [4], [1], [`eqEnable`],
    [5], [5], [`eq1`: type, level, freq, Q, reserved],
    [10], [5], [`eq2`: type, level, freq, Q, reserved],
    [15], [6], [`send1`: type, assign, level, pan, width, reserved],
    [21], [7], [`send2`: type, assign, level, pan, width, reserved, reserved],
    [28], [4], [reserved],
  ),
  caption: [Studio input (`FXInput`, 32 bytes)],
)

=== The buses

#figure(
  table(
    align: left,
    columns: (auto, auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Offset*], [*Size*], [*Field*], [*Role*]),
    [0], [1], [`version`], [Version],
    [1], [1], [`busID`], [Bus number],
    [2], [2], [`multiEffect`], [Object ID of the insert `KDFX_PRESET`, 0 for an empty bus],
    [4], [1], [`alloc`], [0 to 3 quarters of a Lisa, `0xFF` when not allocated],
    [5], [1], [`auxLevel`], [0 to 127],
    [6], [1], [`auxBal`], [0 to 127],
    [7], [1], [`mixLevel`], [0 to 127],
    [8], [1], [`mixBal`], [0 to 127],
    [9], [1], [`wetDry`], [Wet/dry],
    [10], [1], [`wetDry2`], [Second wet/dry],
    [11], [1], [`auxSend`], [Multi-bus routing: 3 indexes of 2 bits, plus 1 flag],
    [12], [1], [`wetDrySel`], [Selection],
    [13], [1], [`wetDrySel2`], [Second selection],
    [14], [1], [`mixSend`], [Mix send],
    [15], [1], [`rfu`], [Reserved],
    [16], [4], [`rfu2`], [Reserved],
  ),
  caption: [Studio bus (`FXBus`, 20 bytes)],
)

The byte at offset 11 is documented as `auxSend` in the K2500 header, with the constraint “must be zero”. The K2600 stores 3 bus indexes in it:

#figure(
  table(
    align: left,
    columns: (auto, auto),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Bits*], [*Role*]),
    [2-3], [Bus index, 0 to 3],
    [4-5], [Bus index, 0 to 3],
    [6-7], [Bus index, 0 to 3],
    [0-1], [Boolean flag],
  ),
  caption: [Routing bits of `FXBus.auxSend`],
)

== The preset

A `KDFX_PRESET` is 48 bytes:

#figure(
  table(
    align: left,
    columns: (auto, auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Offset*], [*Size*], [*Field*], [*Role*]),
    [0], [1], [`version`], [Version],
    [1], [1], [`inputGain`], [Input gain],
    [2], [2], [`theAlgID`], [Object ID of the `KDFX_ALG`],
    [4], [44], [`paramVals`], [1 byte per parameter, in the order of the algorithm],
  ),
  caption: [Effect preset (`MultiFX`, 48 bytes)],
)

A preset with more than 44 parameters uses a block of 96 bytes: the same header followed by 92 parameter bytes. The
name of the preset is the name of the object, not a string inside the data. The bytes beyond the parameter count of
the algorithm stay at 0.

== The algorithm

A `KDFX_ALG` starts with an `fxalgb7` header:

#nonum[
```
label[4]        magic, "Rvrb" or "GRvb"
alloc           byte
version         byte
numVariables    word
numTokens       word
paramOffset     word, relative to the label
stuff[]
```
]

At `paramOffset` sits a `paramb`:

#nonum[
```
dataSize        word
numParams       word
dpb[]           parameter descriptors
```
]

Each descriptor gives a parameter name and an `adpb`:

#nonum[
```
paramID, adjMin, adjMax, adjUnits, adjDispFunc
depthMin, depthMax, depthUnits, depthDispFunc
adjInit, depthInit, rebuildFlag, rfu[7]
numItems, theItems[]
```
]

A descriptor can also carry an `FXParam`: name of 8 bytes, value, format, units, low value, high value, and a table of
128 coefficients that converts the parameter into a DSP coefficient.

The order of the descriptors is the order of `paramVals`. `numParams` includes a `Clear` parameter, so the number of
real parameters is `numParams - 1`. The 4 algorithms of the base bank expose 10, 24, 17 and 31 real parameters:

#figure(
  table(
    align: left,
    columns: (auto, auto, auto, auto),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*ID*], [*Algorithm*], [*Parameters*], [*Preset block*]),
    [1], [MiniVerb], [10], [44],
    [2], [Dual MiniVerb], [24], [44],
    [3], [Gated MiniVerb], [17], [44],
    [4], [Classic Place], [31], [44],
  ),
  caption: [The 4 algorithms of the base bank],
)

== The chain

#nonum[
```
PROGRAM
  FX_ROOT (tag 0x68): studio
    STUDIO (0x8C)
      auxFXID -> KDFX_PRESET (0x8D)
      theBusses[4]
        multiEffect -> KDFX_PRESET (0x8D)
                         theAlgID -> KDFX_ALG (0x8F)
```
]

The `FX_PART` segments (tag `0x69`) of the program select the parameters to modulate in the preset; their `strip`
field is a 4-bit mask.
