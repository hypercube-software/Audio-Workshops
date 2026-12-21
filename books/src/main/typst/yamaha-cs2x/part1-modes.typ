#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Modes and Bank Select", l: "chap-modes")

The CS2x plays in Performance mode or in a multitimbral mode. In Performance mode it plays 1
Performance of up to 4 Layers on 1 MIDI channel, with Parts 5 to 16 of the Multi available to an
external sequencer. In Multi mode it plays 16 Parts on 16 MIDI channels, in XG or GS mode.

== Mode selection

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Mode*], [*Selection*], [*Notes*]),
    [Performance (PFM)], [`CMD_PARAM` at `0x500006` with data `03`], [Default at power-on],
    [XG / Multi Play], [`CMD_XG_ON`, or `CMD_PARAM` at `0x500006` with data `01`], [Multi Play with XG voices],
    [GM], [`F0 7E 7F 09 01 F7`], [Switches to XG mode with the GM reset values; wait about 50 ms],
    [GS], [`CMD_PARAM` at `0x500006` with data `00`, or `CMD_GS_ON`], [Roland GS compatibility mode; 16 Parts, 614 normal voices and 10 drum voices],
  ),
  caption: [The modes of the CS2x],
)

The CS2x System parameter "Sound Module Mode" at `0x500006` takes values from `00` to `03`: `00`
for GS mode, `01` for XG mode and `03` for Performance mode. `CMD_GS_ON` (the Roland GS Reset) also
selects GS mode. GM is a configuration inside XG mode. `CMD_GM_ON`
keeps the CS2x in XG mode and resets the XG parameters to the GM Level 1 values; the XG bank map
remains available.

GS mode ends with `CMD_XG_ON`, `CMD_GM_ON`, a `CMD_PARAM` at `0x500006` with data `01` or `03`,
or a press on the PERFORMANCE or MULTI button.

== Bank Select rules

Bank Select is sent as CC0 (MSB), CC32 (LSB), then Program Change. A new bank selection takes
effect only when the following Program Change arrives. Program Change runs from 0 to 127 in MIDI
and shows 1 to 128 on the LCD: display = Program Change + 1.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Mode*], [*Bank MSB*], [*Bank LSB*], [*Bank*]),
    [XG], [`00`], [`00` to `65`], [XG000 to XG101, normal voices],
    [Performance], [`3F`], [`00` to `14`], [PRE0 to PRE20, voices for Performances (PRE12 = drums)],
    [Performance], [`3F`], [`40`], [Preset Performance Bank 1, LCD 64],
    [Performance], [`3F`], [`41`], [User Performance Bank 1, LCD 65],
    [Performance], [`3F`], [`42`], [Preset Performance Bank 2, LCD 66],
    [Performance], [`3F`], [`43`], [User Performance Bank 2, LCD 67],
    [XG], [`40`], [`00`], [SFX, LCD 102, 49 SFX voices],
    [XG], [`7E`], [`00`], [SFXKIT, LCD 126, 2 SFX drum kits],
    [XG], [`7F`], [`00`], [DRUM, LCD 127, 18 XG drum kits],
    [GS], [`00` to `0B`, `10` to `13`, `18` to `1A`, `20`, `21`, `28`, `7E`, `7F`], [`00`], [Normal voices and drum voices],
  ),
  caption: [The Bank Select pairs of each mode],
)

In XG mode, Bank Select MSB `00` accepts the LSB values `0` to `101` listed in the Data List:
`0`, `1`, `3`, `6`, `8`, `12`, `14`, `16` to `20`, `24` to `28`, `32` to `43`, `45`, `64` to `73`
and `96` to `101`. The Data List gives the receiver rules for each MSB:

- MSB `00` selects an XG normal voice bank; an LSB outside the implemented list is ignored.
- MSB `3F` selects the Performance banks and the PRE voices in Performance mode: LSB `40` for
  Preset Bank 1, `41` for User Bank 1, `42` for Preset Bank 2, `43` for User Bank 2, and `00` to
  `14` for PRE0 to PRE20.
- MSB `40` selects the SFX normal bank (LCD 102).
- MSB `7E` selects the SFX kits, MSB `7F` selects the XG drum kits.
- Other MSB values select silence. With 1 of the 5 active MSB values, an illegal LSB is ignored.

In GS mode, Bank Select LSB is fixed to `00` and MSB selects the bank. A drum part selects its
drum voice with Program Change only.

== The GM configuration

`CMD_GM_ON` selects the GM configuration of XG mode and resets the XG parameters to the GM Level 1
values:

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Parameter*], [*Reset value*], [*Role*]),
    [Volume], [`100`], [Channel volume],
    [Pan], [`64`], [Centre],
    [Program], [`1`], [Grand Piano],
    [Bank Select MSB], [`0`], [XG normal bank],
    [Reverb Depth], [`4`], [Reverb send],
    [Pitch Bend], [`0`], [Centre],
    [Modulation], [`0`], [Off],
    [Expression], [`127`], [Full level],
    [Sustain, Sostenuto], [`0`], [Off],
    [RPN], [unassigned], [No registered parameter],
    [Portamento Control], [reset], [No source note],
    [MIDI Master Volume], [`127`], [Full level],
    [Pitch Bend Sensitivity], [`2`], [2 semitones],
    [Fine Tune], [`0`], [Centre],
    [Coarse Tune], [`0`], [Centre],
  ),
  caption: [The GM configuration values],
)

The whole XG bank map remains available. The active bank returns to `00/00`, so programs 1 to 128
select the 128 Bank 0 Capital tones in the GM program layout, and the drum channel returns to the
standard drum kit. A later Bank Select selects the XG variation banks again.

== The selection domains

The *Performance domain* holds 4 banks of 128 Performances: Preset Bank 1 at Bank Select MSB `3F`,
LSB `40`, Preset Bank 2 at `3F 42`, User Bank 1 at `3F 41` and User Bank 2 at `3F 43`. The other
rows give the voice domains of the Performance Layers, XG and GS.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto),
    head([*Mode*], [*Group*], [*Bank MSB*], [*Bank LSB*], [*Program Change*], [*Count*]),
    [Performance], [Preset Performance Bank 1], [`3F`], [`40`], [0–127], [128],
    [Performance], [Preset Performance Bank 2], [`3F`], [`42`], [0–127], [128],
    [Performance], [User Performance Bank 1], [`3F`], [`41`], [0–127], [128],
    [Performance], [User Performance Bank 2], [`3F`], [`43`], [0–127], [128],
    [Performance], [PRE00 to PRE11, PRE13 to PRE20], [`3F`], [`00` to `0B`, `0D` to `14`], [valid slots 0–127], [1631 entries],
    [Performance], [PRE12 drum kits], [`3F`], [`0C`], [0–21], [22],
    [XG], [Normal voices], [`00`], [`00` to `65`], [listed programs], [537],
    [XG], [SFX], [`40`], [`00`], [listed programs], [49],
    [XG], [Drum kits], [`7F`], [`00`], [0, 1, 2, 3, 8, 9, 16, 17, 24, 25, 26, 27, 28, 29, 32, 33, 40, 48], [18],
    [XG], [SFX kits], [`7E`], [`00`], [0–1], [2],
    [GS], [Normal voices], [`00` to `0B`, `10` to `13`, `18` to `1A`, `20`, `21`, `28`, `7E`, `7F`], [`00`], [listed programs], [678 entries],
    [GS], [Drum kits], [fixed], [fixed], [0, 8, 16, 24, 25, 32, 40, 48, 56, 127], [10],
  ),
  caption: [The selection domains of the CS2x],
)

The XG normal voices use Bank Select MSB `00` and LSB banks `00` to `65`, with the SFX bank at MSB
`40` and LSB `00`. The bank numbers in the tables below are the decimal bank numbers printed in
the Data List (LCD banks); the bank labels are those of the Data List.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Bank LSB*], [*Name*], [*Voices*]),
    [`00`], [Bank 0 basic], [128],
    [`01`], [KSP], [10],
    [`03`], [Stereo], [4],
    [`06`], [Single], [4],
    [`08`], [Slow], [7],
    [`0C`], [Fast Decay], [5],
    [`0E`], [Double Attack], [3],
    [`10`], [Bright 1], [7],
    [`11`], [Bright 2], [2],
    [`12`], [Dark 1], [14],
    [`13`], [Dark 2], [4],
    [`14`], [Resonant], [4],
    [`18`], [Attack], [7],
    [`19`], [Release], [3],
    [`1A`], [Sweep], [1],
    [`1B`], [Resonant Sweep], [9],
    [`1C`], [Muted], [2],
    [`20`], [Detune 1], [19],
    [`21`], [Detune 2], [4],
    [`22`], [Detune 3], [3],
    [`23`], [Octave 1], [16],
    [`24`], [Octave 2], [4],
    [`25`], [5th 1], [4],
    [`26`], [5th 2], [2],
    [`27`], [Bend], [1],
    [`28`], [Tutti 1], [29],
    [`29`], [Tutti 2], [15],
    [`2A`], [Tutti 3], [4],
    [`2B`], [Velo-Switch], [7],
    [`2D`], [Velo-Xfade], [12],
    [`40`], [Other waves 1], [55],
    [`41`], [Other waves 2], [38],
    [`42`], [Other waves 3], [20],
    [`43`], [Other waves 4], [12],
    [`44`], [Other waves 5], [10],
    [`45`], [Other waves 6], [5],
    [`46`], [Other waves 7], [4],
    [`47`], [Other waves 8], [4],
    [`48`], [Other waves 9], [4],
    [`49`], [Other waves 10], [1],
    [`60`], [Other instr 1], [27],
    [`61`], [Other instr 2], [12],
    [`62`], [Other instr 3], [5],
    [`63`], [Other instr 4], [2],
    [`64`], [Other instr 5], [2],
    [`65`], [Other instr 6], [2],
  ),
  caption: [The XG normal voice banks of the CS2x],
)

The XG SFX bank is Bank Select MSB `40`, LSB `00`, with 49 voices.

#figure(
  ptable(
    columns: (auto, auto),
    head([*Bank MSB*], [*Voices*]),
    [`00`], [128],
    [`01`], [55],
    [`02`], [25],
    [`03`], [15],
    [`04`], [13],
    [`05`], [12],
    [`06`], [7],
    [`07`], [4],
    [`08`], [64],
    [`09`], [19],
    [`0A`], [6],
    [`0B`], [2],
    [`10`], [30],
    [`11`], [7],
    [`12`], [4],
    [`13`], [2],
    [`18`], [13],
    [`19`], [4],
    [`1A`], [1],
    [`20`], [8],
    [`21`], [1],
    [`28`], [2],
    [`7E`], [128; programs 65 to 128 are Silence],
    [`7F`], [128],
  ),
  caption: [The GS normal voice banks of the CS2x],
)

The GS normal voices use Bank Select LSB `00`; the table gives the voice count per MSB. The 678
listed rows include the 64 Silence entries of bank `7E`, leaving 614 sounding voices.

#figure(
  ptable(
    columns: (auto, auto),
    head([*Bank*], [*Filled entries*]),
    [PRE00], [128],
    [PRE01], [111],
    [PRE02], [51],
    [PRE03], [24],
    [PRE04], [128],
    [PRE05], [103],
    [PRE06], [47],
    [PRE07], [22],
    [PRE08], [128],
    [PRE09], [111],
    [PRE10], [51],
    [PRE11], [25],
    [PRE12 (drums)], [22],
    [PRE13], [128],
    [PRE14], [109],
    [PRE15], [66],
    [PRE16], [34],
    [PRE17], [128],
    [PRE18], [112],
    [PRE19], [73],
    [PRE20], [52],
  ),
  caption: [The Voices for Performances banks of the CS2x],
)

The 21 PRE banks hold 1,653 filled entries: 1,631 voices in PRE00 to PRE11 and PRE13 to PRE20, and
22 drum kits in PRE12.
