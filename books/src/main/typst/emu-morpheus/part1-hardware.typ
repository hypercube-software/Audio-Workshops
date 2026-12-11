#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The hardware", l: "chap-hardware")

The 2 modules are 1-unit rack machines of the same generation, with the same processor, the same voice count and
the same filter design. This chapter describes the common hardware and the 2 ROM sets, because the ROM is what
separates the machines for a SysEx tool.

#figure(
  block[
    #set text(size: 8.5pt)
    #grid(
      columns: (1fr, 1fr),
      column-gutter: 8pt,
      row-gutter: 4pt,
      image("assets/morpheus-inside.jpg", width: 100%),
      image("assets/ultraproteus-inside.jpg", width: 100%),
      align(center)[*Morpheus*],
      align(center)[*UltraProteus*],
    )
  ],
  caption: [The 2 machines open#footnote[Photos: deepsonic.ch,
    #link("https://www.deepsonic.ch/deep/htm/e-mu_morpheus.php")[Morpheus] and
    #link("https://www.deepsonic.ch/deep/htm/e-mu_ultraproteus.php")[UltraProteus].]],
)

The 2 photographs show the same case, the same board and the same rear connectors: the UltraProteus
differs by its sample ROMs and its firmware, not by its architecture.

== The processor and the voice engine

- The CPU is a *Motorola 68020* running at roughly 25 MIPS. It runs the operating system, scans the panel, reads
  the MIDI input and drives the sound engine.
- The engine plays *32 voices*. Each voice has its own *Z-plane filter*, which is where the character of the 2
  machines comes from.
- The samples are *16-bit* at *39 kHz*. The output stage uses 6 *AD1860* 16-bit converters, 2 per stereo pair.
- The audio outputs are *Main*, *Sub1* and *Sub2*, each stereo, plus a headphone socket on the front panel.
- The MIDI ports are *IN*, *OUT* and *THRU*.

The Morpheus holds *8 MB* of sample ROM. The UltraProteus holds *16 MB* in the box. The 2 machines use the same
filter table and the same voice architecture; the UltraProteus adds filters and waveforms but no voice.

== The 2 sample ROMs

A *waveform* is 1 entry of the sample ROM: an index, a name and a block of samples. The SysEx protocol exposes the
*index* and the *name* through the `QWLIST` request, and nothing else: there is no dump of a waveform and no way to read
its samples over MIDI.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Machine*], [*ROM*], [*Waveforms*], [*Romsets*]),
    [Morpheus], [`8` MB], [`242`], [Romset 7, indices `0x701` to `0x7F2`],
    [UltraProteus], [`16` MB], [`470`], [Romsets 9 and 10, indices `0x901` to `0x9FF` and `0xA01` to `0xAD7`],
  ),
  caption: [The 2 sample ROMs],
) <tab-roms>

The UltraProteus divides its ROM in 2 *romsets*. Romset 9 holds *255* waveforms and romset 10 holds *215*. The index of
a waveform is `(romset << 8) + index`, so the 2 ranges start at `0x900` and `0xA00`. The value `0x900` is the *None*
entry of a layer and does not appear in the list; the first waveform of romset 10 is `0xA01`, not `0xA00`.

The 4 cards of the Morpheus and the 6 cards of the UltraProteus carry *presets only*. A card slots into the
PCMCIA bay and adds a bank, with no waveform and no filter. A card preset therefore plays with the ROM of the host
unit, which is why the UltraProteus never gains a Morpheus waveform by inserting a card.

== The Z-plane filter

A Z-plane filter is a set of *filter frames* and a rule that moves between them. A frame is a snapshot of the
filter settings: a 14-pole low-pass, a low-pass followed by parametric equalisers, a comb, a vowel formant, and so
on. The filter type selects the frames, and 3 parameters of the layer move inside them:

- *Filter Morph* (word `+31`) interpolates between the frames of the type.
- *Filter Freq Track* (word `+32`) follows the note number, so that the filter opens or closes across the
  keyboard.
- *Filter Transform 2* (word `+33`) applies the second transform of the type, which the filter list reports
  through its *transform* code.

The filter list of the `QFLIST` request describes each filter with a name and its transform code. The code tells how
many frames the filter interpolates: 2, 4, 6 or 8. A code of `0` is the *null filter*, which bypasses the filter
section.

The 2 machines share that table. The Morpheus lists *198* entries, the null filter and 197 filters, and the
UltraProteus lists *289*: the first 198 entries are identical, name for name and index for index, and the
UltraProteus adds its own above ID 407. #cref(<chap-filters>) gives the table and the consequence for a
conversion.

== The front panel and the memory

The panel has a *16 x 2 character LCD*, 8 menu and navigation buttons, the *DEMO* button under the display and 1 data
wheel. The 8 buttons are the 4 edit menus (*MASTER*, *PRESET*, *MIDIMAP*, *HYPER*) and 4 navigation buttons (*CURSOR*
left and right, *COPY*, *HOME/ENTER*).

The RAM keeps *128 presets*, *128 hyperpresets* and *16 midimaps* on the Morpheus; the UltraProteus keeps the same
counts. A lithium battery backs that RAM on both units: a *CR2032* or a *BR-2330* depending on the board revision, both
replaceable from the top cover. When the battery is empty, the RAM comes back as `-defPreset-` and `-defHyper-`
entries, and the unit still plays its ROM bank.

The operating system lives in an *EPROM* on the 68020 board. There is no firmware update over MIDI: the OS changes
with the chip. For a SysEx tool this has no consequence, since the 2 lists a conversion needs, the waveforms and the
filters, are read from the unit with `QWLIST` and `QFLIST`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Item*], [*Value*]),
    [CPU], [Motorola 68020, 25 MIPS],
    [Voices], [32],
    [Sample format], [16-bit, 39 kHz],
    [DAC], [6 x AD1860],
    [Outputs], [Main, Sub1, Sub2, headphones],
    [MIDI], [IN, OUT, THRU],
    [Display], [16 x 2 characters],
    [Rack space], [1 unit],
    [Power], [25 W],
    [Backup], [Lithium cell, CR2032 or BR-2330],
  ),
  caption: [Hardware of the 2 modules],
)
