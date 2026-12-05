#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Global settings", l: "chap-global")

The global settings are 1 block of 20 useful bytes, or 23 bytes on the wire, inside a 35-byte
message.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Access*], [*Message*], [*Address*]),
    [Block], [`CMD_READ` / `DMP_DATA` type `00`], [`a2` = `00`, `a3` = `00`],
    [Individual parameter], [`CMD_READ` / `DMP_DATA` type `08`], [14-bit parameter offset],
  ),
  caption: [The 2 accesses to the global block],
)

The block has 1 destination: the edit buffer. A write applies the settings at once. The block has no
stored bank in the protocol; the factory defaults come back with `CMD_RESTORE`.

The first 19 bytes are parameters. Dump index `19` is a reserved byte at the end of the block.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 00`], [0], [`Octave`], [61-68 (-3 to +3)],
    [`00 01`], [1], [`Transpose`], [48-72 (-12 to +12)],
    [`00 02`], [2], [`MasterTune`], [14-114 (-50 to +50)],
    [`00 03`], [3], [`MasterTempo`], [50-300],
    [`00 04`], [4], [`GlobalChan`], [0-15],
    [`00 05`], [5], [`MidiOutMode`], [0-1],
    [`00 06`], [6], [`LocalMode`], [0-1],
    [`00 07`], [7], [`VelCurve`], [0-3],
    [`00 08`], [8], [`FixedVel`], [1-127],
    [`00 09`], [9], [`MidiReceiveClockMode`], [0-2],
    [`00 0A`], [10], [`MidiTransmitClockMode`], [0-2],
    [`00 0B`], [11], [`MidiSingleSel_f`], [Off/On],
    [`00 0C`], [12], [`MidiMultiSel_f`], [Off/On],
    [`00 0D`], [13], [`ArpegRoute`], [0-1],
    [`00 0E`], [14], [`SustainPedal CC`], [0-134],
    [`00 0F`], [15], [`ExpressionPedal CC`], [0-131],
    [`00 10`], [16], [`ModulationWheel CC`], [0-131],
    [`00 11`], [17], [`UsbRecord_f`], [Off/On],
    [`00 12`], [18], [`MonoRecord_f`], [Off/On],
  ),
  caption: [The 19 global parameters],
)

The 19 parameters fall into 4 groups.

== Tuning and tempo

- `Octave` shifts the octave, from `-3` to `+3`.
- `Transpose` shifts the pitch, from `-12` to `+12` semitones.
- `MasterTune` shifts the tuning, from `-50` to `+50` cents.
- `MasterTempo` sets the tempo, from `50` to `300` BPM.

The encoded values are centred: `Octave` is `61` to `68`, `Transpose` `48` to `72` and
`MasterTune` `14` to `114`.

== MIDI and the channel

- `GlobalChan` sets the MIDI channel, from `0` to `15`.
- `MidiOutMode` and `LocalMode` select the MIDI output and the local control.
- `VelCurve` selects the velocity curve, from `0` to `3`.
- `FixedVel` sets the fixed velocity, from `1` to `127`.
- `MidiReceiveClockMode` and `MidiTransmitClockMode` select the clock source and the clock output,
  from `0` to `2`.

`MidiSingleSel_f` and `MidiMultiSel_f` are Off/On fields for the selection of the Single and Multi
modes over MIDI.

== Performance controls

- `ArpegRoute` selects the arpeggiator route, from `0` to `1`.
- `SustainPedal CC`, `ExpressionPedal CC` and `ModulationWheel CC` set the controller used by the 3
  performance controls.

The 3 controller fields accept values above `127`: `SustainPedal CC` up to `134`, and the 2 others
up to `131`.

== Recording

`UsbRecord_f` and `MonoRecord_f` turn the USB recording and the mono recording on or off. The 2
fields are Off/On values, encoded as described in #cref(<chap-encodings>).
