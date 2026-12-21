#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Modes and Bank Select", l: "chap-modes")

The CS1x plays in Performance mode or in a multitimbral mode. In Performance mode it plays 1
Performance of up to 4 Layers on 1 MIDI channel, with Parts 5 to 16 of the Multi available to an
external sequencer. In Multi mode it plays 16 Parts on 16 MIDI channels, in XG or GS mode.

== Mode selection

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Mode*], [*Selection*], [*Notes*]),
    [Performance (PFM)], [`CMD_PARAM` at `0x500006` with data `03`], [Default at power-on],
    [XG], [`CMD_XG_ON`, or `CMD_PARAM` at `0x500006` with data `01`], [Multi Play with XG voices],
    [GS], [`CMD_GS_ON`], [Roland GS compatibility mode; 16 Parts, 579 normal voices and 10 drum voices],
  ),
  caption: [The modes of the CS1x],
)

The CS1x System parameter "Sound Module Mode" at `0x500006` takes values from `00` to `03`. The
Data List gives `01` for XG mode and `03` for Performance mode; `CMD_GS_ON` selects GS mode (`00`).
GM is not another mode: it is a configuration inside XG mode. `CMD_GM_ON` keeps the CS1x in XG mode
and resets the XG parameters to the GM Level 1 values; the XG bank map remains available.

GS mode ends with `CMD_XG_ON`, `CMD_GM_ON`, a `CMD_PARAM` at `0x500006` with data `01` or `03`, or
a press on the PERFORMANCE or MULTI button.

== Bank Select rules

Bank Select is sent as CC0 (MSB), CC32 (LSB), then Program Change. A new bank selection takes
effect only when the following Program Change arrives. Program Change runs from 0 to 127 in MIDI
and shows 1 to 128 on the LCD: display = Program Change + 1.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Mode*], [*Bank MSB*], [*Bank LSB*], [*Bank*]),
    [XG], [`00`], [`00` to `65`], [XG000 to XG101, normal voices],
    [XG], [`40`], [`00`], [SFX, LCD 102, 42 voices],
    [Performance], [`3F`], [`40`], [Preset Performances],
    [Performance], [`3F`], [`41`], [User Performances],
    [Performance], [`3F`], [`00` to `0C`], [PRE0 to PRE12, Performance Layers],
    [XG], [`7E`], [`00`], [SFXKIT, LCD 126, 2 SFX drum kits],
    [XG], [`7F`], [`00`], [DRUM, LCD 127, 9 XG drum kits],
    [GS], [`00` to `28`, `7E`, `7F`], [`00`], [Normal voices and drum voices],
  ),
  caption: [The Bank Select pairs of each mode],
)

In XG mode, Bank Select MSB `00` accepts the LSB values `0`, `1`, `3`, `5`, `8`, `12`, `14`, `16`
to `20`, `24`, `25`, `27`, `28`, `32` to `43`, `45`, `64` to `72` and `96` to `101`. In
Performance mode, Bank Select MSB `3F` selects the Performance banks and the PRE Layer voices. The
Data List gives the receiver rules for each MSB:

- MSB `00` selects an XG normal voice bank; an LSB outside the implemented list is ignored.
- MSB `3F` selects the Performance banks in Performance mode: LSB `40` for Preset Performances,
  LSB `41` for User Performances and LSB `00` to `0C` for PRE0 to PRE12.
- MSB `40` selects the SFX normal bank.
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
select the 128 Bank 0 Capital tones in the GM program layout, and channel 10 returns to the
standard drum kit. A later Bank Select selects the XG variation banks again.

== The selection domains

The *Performance domain* holds 2 banks of 128 Performances: the Preset Performances at
Bank Select MSB `3F`, LSB `40`, and the User Performances at Bank Select MSB `3F`, LSB `41`.
The other rows give the voice domains of the Performance Layers, XG and GS.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto),
    head([*Mode*], [*Group*], [*Bank MSB*], [*Bank LSB*], [*Program Change*], [*Count*]),
    [Performance], [Preset Performance], [`3F`], [`40`], [0–127], [128],
    [Performance], [User Performance], [`3F`], [`41`], [0–127], [128],
    [Performance], [PRE0 to PRE11], [`3F`], [`00` to `0B`], [0–127], [909],
    [Performance], [PRE12 drum kits], [`3F`], [`0C`], [0–5], [6],
    [XG], [Normal voices], [`00`], [`00` to `65`], [listed programs], [438],
    [XG], [SFX], [`40`], [`00`], [listed programs], [42],
    [XG], [Drum kits], [`7F`], [`00`], [0, 1, 8, 16, 24, 25, 32, 40, 48], [9],
    [XG], [SFX kits], [`7E`], [`00`], [0, 1], [2],
    [GS], [Normal voices], [`00` to `28`, `7E`, `7F`], [`00`], [0–127], [579],
    [GS], [Drum voices], [fixed], [fixed], [0, 8, 16, 24, 25, 32, 40, 48, 56, 127], [10],
  ),
  caption: [The selection domains of the CS1x],
)

The XG normal voice banks use Bank Select MSB `00` and LSB `000` to `101`, with the SFX bank at MSB
`40` and LSB `000`. The bank numbers in the table are the decimal bank numbers printed in the Data
List (LCD banks); the SFX bank at MSB `40` is LCD bank `102`. Bank `039` is named Bend in the Data
List but lists no voices.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Bank*], [*Name*], [*Voices*]),
    [`000`], [Bank 0 basic], [128],
    [`001`], [KSP], [10],
    [`003`], [Stereo], [3],
    [`006`], [Single], [4],
    [`008`], [Slow], [7],
    [`012`], [Fast Decay], [3],
    [`014`], [Double Attack], [2],
    [`016`], [Bright 1], [7],
    [`017`], [Bright 2], [2],
    [`018`], [Dark 1], [13],
    [`019`], [Dark 2], [4],
    [`020`], [Resonant], [4],
    [`024`], [Attack], [6],
    [`025`], [Release], [3],
    [`027`], [Resonant Sweep], [7],
    [`028`], [Muted], [2],
    [`032`], [Detune 1], [18],
    [`033`], [Detune 2], [4],
    [`034`], [Detune 3], [3],
    [`035`], [Octave 1], [12],
    [`036`], [Octave 2], [1],
    [`037`], [5th 1], [3],
    [`038`], [5th 2], [1],
    [`039`], [Bend, no voice listed], [0],
    [`040`], [Tutti 1], [27],
    [`041`], [Tutti 2], [15],
    [`042`], [Tutti 3], [4],
    [`043`], [Velo-Switch], [6],
    [`045`], [Velo-Xfade], [11],
    [`064`], [Other waves 1], [40],
    [`065`], [Other waves 2], [24],
    [`066`], [Other waves 3], [14],
    [`067`], [Other waves 4], [7],
    [`068`], [Other waves 5], [3],
    [`069`], [Other waves 6], [2],
    [`070`], [Other waves 7], [2],
    [`071`], [Other waves 8], [2],
    [`072`], [Other waves 9], [1],
    [`096`], [Other instruments 1], [16],
    [`097`], [Other instruments 2], [10],
    [`098`], [Other instruments 3], [4],
    [`099`], [Other instruments 4], [1],
    [`100`], [Other instruments 5], [1],
    [`101`], [Other instruments 6], [1],
    [`102`], [SFX at MSB `40`], [42],
  ),
  caption: [The XG normal voice banks of the CS1x],
)

The GS normal voices use 579 entries across banks 0 to 40, 126 and 127, with Program Change
0 to 127. The 10 drum voices are selected by Program Change on a drum part.
