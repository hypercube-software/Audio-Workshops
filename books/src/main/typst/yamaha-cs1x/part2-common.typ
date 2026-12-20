#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Performance Common", l: "chap-perf-common")

The Performance Common structure holds the name, the category, the volume, the scenes, the knobs
and the arpeggiator of a Performance. It is 46 bytes long (`0x2E`); a `DMP_BLOCK` answer is 57
bytes (`0x39`). It is used at the 2 addresses of #cref(<chap-perf-map>):

- Current Performance Common at `0x600000`, the edit buffer;
- User Performance Common at `0x70pp00`, where `pp` is the User Performance number `00` to `7F`.

#figure(
  ptable(
    columns: (auto, auto, 1fr, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`00`], [8], [Performance Name 1–8], [`20` to `7F` ASCII], [`InitPerf`],
    [`08`], [1], [Performance Category], [`00` to `54`; `--`, `Pf` to `Wv`], [`00`],
    [`09`], [1], [Common Volume], [`00` to `7F` = 0 to 127], [`64`],
    [`0A`], [6], [Scene 1 for Knob 1–6], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`10`], [6], [Scene 2 for Knob 1–6], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`16`], [6], [Knob 1–6 Value], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`1C`], [2], [Knob 6 Parameter 1], [Byte 1 `00` to `03` = Layer 1 to 4; Byte 2 `00` to `1E` = off, 1 to 29], [`00 00`],
    [`1E`], [2], [Knob 6 Parameter 2], [Byte 1 `00` to `03` = Layer 1 to 4; Byte 2 `00` to `1E` = off, 1 to 29], [`01 00`],
    [`20`], [2], [Knob 6 Parameter 3], [Byte 1 `00` to `03` = Layer 1 to 4; Byte 2 `00` to `1E` = off, 1 to 29], [`02 00`],
    [`22`], [2], [Knob 6 Parameter 4], [Byte 1 `00` to `03` = Layer 1 to 4; Byte 2 `00` to `1E` = off, 1 to 29], [`03 00`],
    [`24`], [1], [Knob 6 Sensitivity 1], [`20` to `60` = −32 to +32; `40` = 0], [`40`],
    [`25`], [1], [Knob 6 Sensitivity 2], [`20` to `60` = −32 to +32; `40` = 0], [`40`],
    [`26`], [1], [Knob 6 Sensitivity 3], [`20` to `60` = −32 to +32; `40` = 0], [`40`],
    [`27`], [1], [Knob 6 Sensitivity 4], [`20` to `60` = −32 to +32; `40` = 0], [`40`],
    [`28`], [1], [Knob 3 Parameter], [`00` = off; `01` to `10` = parameters 1 to 16], [`00`],
    [`29`], [2], [Arpeggiator Tempo], [14-bit value: `00 00` = MIDI clock; value 1 to 201 = 40 to 240 BPM], [`00 65`],
    [`2B`], [1], [Arpeggiator Type], [`00` to `1D` = 30 types, see the table below], [`09`],
    [`2C`], [1], [Arpeggiator Subdivide], [`00` to `09`, see the table below], [`07`],
    [`2D`], [1], [Arpeggiator On/Off], [`00` to `05`; `0` = off, `1` = on, `2` = hold; bit 2 = split on/off], [`00`],
  ),
  caption: [The Performance Common structure],
)

The default name is the 8 ASCII bytes `I n i t P e r f`. The *Performance Category* selects the
category shown before the name; the Data List gives the values from `00` (`--`) to `54` (`Wv`).

The *Knob 6 Parameters* select the Layer and the parameter controlled by each of the 4 subtractive
knobs of Knob 6. The *Knob 6 Sensitivities* scale those 4 controls. The *Knob 3 Parameter* selects
the parameter of the Assign 1 knob.

== The arpeggiator

The arpeggiator type list has 30 entries. The instrument stores the type as a 0-based index, from
`00` to `1D`; the Data List prints the list with 1-based numbers.

#figure(
  ptable(
    columns: (auto, auto),
    head([*Index*], [*Name*]),
    [`00`], [UpOct1],
    [`01`], [UpOct2],
    [`02`], [UpOct4],
    [`03`], [DwOct1],
    [`04`], [DwOct2],
    [`05`], [DwOct4],
    [`06`], [UpDwAOct1],
    [`07`], [UpDwAOct2],
    [`08`], [UpDwAOct4],
    [`09`], [UpDwBOct1],
    [`0A`], [UpDwBOct2],
    [`0B`], [UpDwBOct4],
    [`0C`], [RandmOct1],
    [`0D`], [RandmOct2],
    [`0E`], [RandmOct4],
    [`0F`], [Techno-A],
    [`10`], [Techno-B],
    [`11`], [Techno-C],
    [`12`], [Techno-D],
    [`13`], [DAHouse],
    [`14`], [SyncopaA],
    [`15`], [SyncopaB],
    [`16`], [Echo&Pan],
    [`17`], [TekkEcho],
    [`18`], [SweepLine],
    [`19`], [PulseLine],
    [`1A`], [BassLineA],
    [`1B`], [BassLineB],
    [`1C`], [BassLineC],
    [`1D`], [BassLineD],
  ),
  caption: [The arpeggiator types],
)

The *Subdivide* parameter takes the values below. The default `07` is 1/16.

#figure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Subdivision*]),
    [`00`], [3/8],
    [`01`], [1/4],
    [`02`], [3/16],
    [`03`], [1/6],
    [`04`], [1/8],
    [`05`], [3/32],
    [`06`], [1/12],
    [`07`], [1/16],
    [`08`], [1/24],
    [`09`], [1/32],
  ),
  caption: [The arpeggiator subdivisions],
)

The *Tempo* is a 14-bit value on 2 bytes at offsets `29` and `2A`: value = MSB × 128 +
LSB. A value of `00 00` selects external MIDI clock. Values 1 to 201 show 40 to 240 BPM; the
displayed tempo is the value + 39. The default `00 65` is the value 101, or 140 BPM.
