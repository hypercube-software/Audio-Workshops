#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI implementation", l: "chap-midi")

The SysEx protocol sits beside the channel messages of the VFX. Both use the same base channel, and the
multitimbral modes give each track its own channel.

== The base channel

The *base channel* is set from 1 to 16 at the front panel, and carried as `0` to `15` on the wire. The SysEx
messages are always sent and received on this channel. A host that changes the setting moves the whole SysEx
port with it.

== The reception modes

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Mode*], [*Reception*]),
    [`OMNI`], [All channels, 1 to 16],
    [`POLY`], [The base channel only],
    [`MULTI`], [12 channels, 1 per track of Multi A and Multi B],
    [`MONO A`], [12 consecutive channels from the base channel, with the program of each track],
    [`MONO B`], [12 consecutive channels, 1 monophonic track per channel],
  ),
  caption: [The reception modes],
) <tab-midi-modes>

In a mono mode, the channel `base - 1` receives the global controllers, with a wrap from 1 to 16: the pitch
bend and the pressure of that channel apply to all the voices. The controllers sent on the channel of a track
stay independent of that global channel.

== The controllers

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*CC*], [*Function*]),
    [`1`], [Modulation wheel],
    [`2`], [Breath],
    [`4`], [Foot pedal],
    [`6`], [Data entry],
    [`7`], [Volume],
    [`64`], [Sustain],
    [`66`], [Sostenuto],
    [`70`], [Patch Select],
    [`92`], [Tremolo],
    [`93`], [Chorus],
    [`94`], [Celeste],
    [`95`], [Phaser],
  ),
  caption: [The assigned controllers],
) <tab-cc>

The controllers `1` to `95` may be assigned to the *External Controller* parameter, `XCTRL`. That source then
follows the value of the chosen controller.

The keyboard sends polyphonic pressure per note (Poly-Key). The unit also receives the pitch bend, the channel
pressure and the polyphonic pressure.

== Program change

The programs are numbered `0` to `179` in memory, and MIDI offers 128 numbers. The VFX uses the last 3 Program
Change numbers as bank selectors. A host sends 2 Program Change messages: the selector, then the program.

#caveat[
  *The VFX uses no CC0 or CC32 bank select.* The bank is selected by a Program Change, not by the MIDI Bank
  Select MSB (CC0) or LSB (CC32). Neither controller is needed, and neither selects a VFX bank.
]

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Selector, as printed*], [*MIDI byte*], [*The next Program Change selects*]),
    [`126`], [`7D`], [Programs `001` to `060` of the internal memory, then `061` to `120` of the cartridge],
    [`127`], [`7E`], [Programs `001` to `060` of the ROM, then `061` to `120` of the cartridge],
    [`128`], [`7F`], [Presets `001` to `020` of the internal memory, `021` to `040` of the cartridge, `041` to `060` of the ROM],
  ),
  caption: [The bank selectors],
) <tab-program-change>

The panel counts from `001` to `128`, and the MIDI byte counts from `000` to `127`, so every value is 1 lower
on the wire. The selector `126` travels as `7D`, `127` as `7E` and `128` as `7F`.

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Target*], [*Selector*], [*Program Change*]),
    [Internal program `001`], [`C0 7D`], [`C0 00`],
    [Internal program `060`], [`C0 7D`], [`C0 3B`],
    [Cartridge program `061`], [`C0 7D`], [`C0 3C`],
    [ROM program `001`], [`C0 7E`], [`C0 00`],
    [Internal preset `001`], [`C0 7F`], [`C0 00`],
    [Cartridge preset `021`], [`C0 7F`], [`C0 14`],
    [ROM preset `041`], [`C0 7F`], [`C0 28`],
  ),
  caption: [Bank selector and program change, channel 1],
) <tab-program-change-examples>

`C0` is the Program Change status on channel 1. On the base channel `n`, from 1 to 16, the status is `C0` plus
`n - 1`, so channel 16 uses `CF`. The data byte of the second message is the displayed program number minus 1:
program `001` sends `00`, program `060` sends `3B`, and cartridge program `061` sends `3C`.

A Program Change `125`, received in the mode `MULTI`, asks that the next Program Change of a track load the
effect of its program into the effect of the Multi.

== The MIDI settings

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Parameter*], [*Values*], [*Effect*]),
    [`SEND-CHAN`], [`BASE`, `TRACK`], [Channel of the notes and controllers that the unit sends],
    [`XPOS`], [`OFF`, `ON`], [Transpose applied to the note numbers that the unit sends],
    [`SYS-EX`], [`OFF`, `ON`], [Reception of the SysEx messages],
    [`CONTROLLERS`], [`OFF`, `ON`], [Sending and reception of the controllers],
    [`PROG CHG`], [`OFF`, `ON`, `NEW`], [Sending and reception of the Program Change],
  ),
  caption: [The MIDI settings],
) <tab-midi-settings>

The setting `SYS-EX` gates the reception only. When it is `OFF`, the unit ignores every incoming SysEx
message, and its own dumps stay available on the output.

#caveat[
  *Check `SYS-EX` before a session.* An editor that receives no answer from the unit has usually met a
  `SYS-EX` set to `OFF`, not a cable fault. The setting is in the MIDI Control page, and the unit keeps it
  across power cycles.
]
