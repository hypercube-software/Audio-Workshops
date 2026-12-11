#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Hardware", l: "chap-hardware")

The TQ-5 is the desktop version of the YS200. The 2 instruments share the FM generator, the converter,
the effect processor and the protocol; the TQ-5 has no keyboard, no wheels and no breath input, and it
adds an 8-track sequencer.

#figure(
  image("assets/tq5-board.jpg", width: 95%),
  caption: [Inside the TQ-5],
)

== The processors

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Function*], [*Component*], [*Role*]),
    [CPU], [Hitachi HD63C03YP], [6803 core, 8 bits, 12 MHz],
    [Program ROM], [Toshiba TC571000D-20, 128 KB], [4 banks of 32 KB],
    [Internal RAM], [128 bytes], [Registers and stack],
    [External RAM], [2 × SANYO LC3564PL, 16 KB], [Battery-backed, user voices and working data],
    [Glue logic], [Yamaha XF148A0], [Bus, panel and display bridge],
    [FM generator], [Yamaha YM2414B], [OPZ, 4 operators per voice, 8 algorithms],
    [Converter], [Yamaha YM3017], [Digital to analog],
    [Effect processor], [Yamaha YM3413, LDSP], [Reverb, delay, echo and distortion],
    [Effect memory], [32 KB PS RAM], [Programs and delay lines],
    [MIDI], [HD63C03 SCI], [IN, OUT, THRU],
    [Display], [LCD, 40 characters on 2 lines], [Editing and menus],
    [Backup], [CR2450, soldered], [Voice and sequencer RAM],
  ),
  caption: [The components of the TQ-5],
) <tab-components>

#figure(
  grid(
    columns: (1fr, 1fr),
    column-gutter: 8pt,
    align(center, image("assets/ym2414b.jpg", width: 100%)),
    align(center, image("assets/ym3413.jpg", width: 100%)),
  ),
  caption: [The YM2414B and the YM3413],
)

The CPU sees the program ROM in the `8000`-`FFFF` window, in 1 of 4 banks of 32 KB. The bank register
selects the bank; the interrupt vectors at the end of each bank carry their own copy.

== The memories

The external RAM occupies 16 KB, mapped at `2000`-`5FFF`. It holds the working data of the instrument:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Range*], [*Size*], [*Content*]),
    [`2000`], [1], [A flag of the firmware],
    [`2001`-`438C`], [100 × 91], [The 100 user voices, 91 bytes each],
    [`438D`-`43E7`], [—], [Working data],
    [`43E8`], [1], [Start of the voice edit buffer],
    [`4B90`-`5FFF`], [—], [Sequencer and working data],
  ),
  caption: [The external RAM],
) <tab-ram>

The FM generator is addressed by 2 registers at `1000` and `1001`: the register number and its value.
The status byte in bit 7 of `1001` signals a busy generator.

== Voices and multitimbrality

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Item*], [*Value*]),
    [Polyphony], [8 voices],
    [Multitimbrality], [8 parts in MULTI mode],
    [Operators], [4 per voice],
    [Algorithms], [8],
    [Waveforms], [8 per operator, OPZ family],
    [LFO], [2, amplitude and pitch],
    [Envelopes], [1 per operator],
    [Filter], [None; the tone is shaped by the envelopes],
    [Split], [2 voices on a connected MIDI keyboard],
  ),
  caption: [The synthesis and the polyphony],
) <tab-synthesis>

In MULTI mode, each of the 8 parts has its own receive channel, level, transposition, note limits, pan
and effect send. The 8 parts share the 8 voices.

== The memories of the front panel

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Memory*], [*Content*]),
    [Preset ROM], [100 voices],
    [User RAM], [100 voices],
    [Card], [100 voices per bank],
    [Performance], [1 configuration of 8 parts, stored in the system setup],
    [Sequencer], [1 song in the internal memory],
    [Memory card], [32 KB RAM or ROM, MCD-32 and MCD-64 compatible],
  ),
  caption: [The memories of the instrument],
) <tab-memories>

The sequencer records 8 tracks at a resolution of 1/39 of a note, with a capacity of 10000 notes. It runs
at 60 to 180 BPM, on its internal clock or on the MIDI clock.

== The interface

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Item*], [*Value*]),
    [Keyboard], [None],
    [Wheels], [None],
    [After touch], [Received over MIDI],
    [Breath controller], [Received over MIDI, CC2],
    [Audio], [2 outputs, L/MONO and R, headphones],
    [MIDI], [IN, OUT, THRU],
    [Power supply], [DC 15 V, PA-1505 adapter, 15 W],
    [Dimensions], [280 × 235 × 70 mm],
    [Weight], [1.5 kg],
  ),
  caption: [The interface of the TQ-5],
) <tab-interface>

== The family

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Model*], [*Relation*]),
    [YS200], [61-key keyboard version, wheels, after touch and breath input, same protocol],
    [YS100], [Simplified keyboard version of the family],
    [B200], [Neighbouring model of the same family],
  ),
  caption: [The models of the family],
) <tab-family>

The TQ-5 and the YS200 share the FM generator, the converter, the effect processor and the SysEx
protocol. The differences lie in the physical interface and in the software version, not in the MIDI
contract.
