#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Hardware", l: "chap-hardware")

The TG-500 is the rack version of the SY85 keyboard. The 2 instruments share the AWM2 synthesis and
the effect processors, with different polyphony, wave memory and memories. The TG-500 has no
keyboard and no sequencer.

#figure(
  image("assets/tg500-board.jpg", width: 92%),
  caption: [Inside the TG-500#footnote[Photo: #link("https://www.deepsonic.ch/deep/htm/yamaha_tg500.php")[Deepsonic].]],
)

== The processors

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Function*], [*Component*], [*Role*]),
    [Main CPU], [Hitachi H8/532 (IC101), 24 MHz], [Main bus, program ROM, RAM, MIDI, cards],
    [Secondary CPU], [Hitachi H8/325 (IC117), 6.144 MHz], [Secondary bus, panel, cards],
    [CPU internal ROM], [32 KB (IC101)], [Boot and panel, version 1.10],
    [Main program ROM], [IC114, 27C040, 512 KB], [Main operating system, version 1.10 or 1.20],
    [Main RAM], [IC115 and IC116, 64 KB], [SRAM],
    [Secondary RAM], [IC120, 32 KB], [SRAM],
    [M3 bus RAM], [IC118, 32 KB], [SRAM],
    [Memory expansion], [SYEMB06, 1 MB], [Optional wave RAM],
    [Wave memory], [WAVEFORM1 and WAVEFORM2, 8 MB], [2 × 4 MB, 1 bank per generation unit],
    [Generation chains], [M3 A–D and DSP1 (IC128, IC129)], [2 chains, PSRAM per DSP],
    [Conversion], [AFD0, DAC PCM55 (IC203)], [Digital to analog],
    [MIDI], [Dedicated interface], [IN, OUT, THRU],
    [Display], [LCD, 24 characters on 2 lines], [Backlit],
  ),
  caption: [The components of the TG-500],
)

The service diagram shows 4 M3 circuits (A–D) and 2 DSP1 processors, organized into 2 generation
chains. The user manual presents them as 2 AWM2 units A and B of 32 notes each.

== The memories

#figure(
  ptable(
    columns: (auto, auto),
    head([*Memory*], [*Content*]),
    [Preset ROM], [252 normal voices, 4 drum voices, 128 performances],
    [Internal RAM], [126 normal voices, 2 drum voices, 64 performances, 16 multis],
    [Normal-voice edit buffer], [The voice being edited],
    [Drum edit buffer], [The drum kit being edited],
    [Wave RAM], [0.5 MB with 1 SYEMB06, 1 MB with 2],
    [Waveform cards], [2 slots of 1 MB ROM],
    [Data cards], [2 slots, MCD64 or voice and performance ROM cards],
  ),
  caption: [The memories of the TG-500],
)

The 2 edit buffers are independent: a normal voice and a drum kit can be edited in turn without
losing either. A full backup reads both.

== Polyphony and multitimbrality

#figure(
  ptable(
    columns: (auto, auto),
    head([*Item*], [*Value*]),
    [Polyphony], [64 notes, 32 per generation unit],
    [Normal voice], [1 wave, 32 notes at most],
    [Performance], [4 layers, up to 64 notes],
    [Multi], [16 instruments, 1 per MIDI channel, up to 64 notes],
    [Effects], [2 DSPs, 90 effect types, serial or parallel],
    [Filter], [Resonant low-pass, several slopes],
    [Envelopes], [1 AEG and 1 FEG per voice],
  ),
  caption: [The synthesis and the polyphony],
)

A normal voice is single-element: it uses 1 wave, and the 4 layers belong to a performance, not to a
voice. The choice of wave therefore fixes the generation unit, and with it the polyphony available
to the voice.

The samples loaded into the wave RAM come from the WAVEFORM2 slot or from the Sample Dump Standard.
The slot 2 is associated with unit B; the voices built on those samples are B voices.

== The interface

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Item*], [*Value*]),
    [Keyboard], [None],
    [Display], [LCD, 24 characters on 2 lines, backlit, 2 LEDs],
    [Panel], [12 buttons],
    [Audio], [Headphones, L/MONO and R, individual outputs 1–4],
    [MIDI], [IN, OUT, THRU],
    [Power supply], [120 V or 220–240 V, 18 W],
    [Dimensions], [440 × 350 × 45 mm],
    [Weight], [4.4 kg],
  ),
  caption: [The interface of the TG-500],
)


== The TG-500 and the SY85

The 2 instruments share the voice format and the effect types, with different sizes and memories. A
bulk of 1 instrument is not interchangeable with the other.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Point*], [*TG-500*], [*SY85*]),
    [Format], [Rack, no keyboard], [61-key keyboard],
    [Polyphony], [64 notes], [30 notes],
    [Wave ROM], [8 MB], [6 MB],
    [Display], [24 × 2], [40 × 2],
    [Sequencer and floppy], [None], [10-song sequencer, 3.5-inch drive],
    [Normal voices], [126 internal], [256 internal],
    [Performances], [64 internal], [128 internal],
    [Multis], [16], [10],
  ),
  caption: [The TG-500 against the SY85],
)

#cref(<chap-cautions>) lists the format differences that a transfer between the 2 instruments meets.
