#import "../common/settings.typ": *
#import "lib.typ": *

#part("The two machines")

#chapter("Overview", l: "chap-overview")

== Why this document?

The *Morpheus* (1993) and the *UltraProteus* (1994) are 2 rack modules of E-mu Systems built around the same
*Z-plane* synthesis. They share one SysEx dialect: the same message, the same device ID, the same 278-word preset,
the same checksum and the same machine language for modulation. A message written for one of them is read by the
other without a translation layer. This guide describes that protocol once, and points out the 2 places where the
machines differ.

The goal is a reference precise enough to implement editors, librarians and backup tools for both units, and to
convert the presets of one machine for the other. The manufacturer's manuals give the message format, the offsets and the
value ranges; this guide adds the measured behaviour: the real waveform indices, the shared filter table, the edit
buffer path, and the correspondence between the 2 waveform ROMs.

== The 2 instruments

#figure(
  image("assets/morpheus-front.jpg", width: 100%),
  caption: [The Morpheus, 1 rack unit, 16 x 2 character display],
) <fig-morpheus-front>

#figure(
  image("assets/ultraproteus-front.jpg", width: 100%),
  caption: [The UltraProteus, same panel and same controls],
) <fig-ultraproteus-front>

The 2 modules use the same box, the same 8 buttons, the same data wheel and the same 16 x 2 display. Their front
panels read *MASTER*, *PRESET*, *MIDIMAP*, *HYPER*, *COPY*, *HOME/ENTER* and the 2 *CURSOR* buttons, plus the
*PCMCIA* card slot. The difference sits behind that panel: the sample ROM, the number of filters and the factory
sound set.

#figure(
  table(
    columns: (auto, 1fr, 1fr),
    align: (left, left, left),
    stroke: 0.5pt,
    fill: (x, y) => if y == 0 { luma(230) },
    table.header([*Property*], [*Morpheus*], [*UltraProteus*]),
    [Year], [1993], [1994],
    [Sample ROM], [8 MB], [16 MB],
    [Waveforms], [`242`], [`470`],
    [Z-plane filters], [`197`], [`288`],
    [Presets], [`128` RAM + `128` ROM + `128` card], [`128` RAM + `128` ROM + card banks],
    [Hyperpresets], [`128` RAM, plus card], [`128` RAM, plus card],
    [Midimaps], [`16`], [`16`],
    [Effects], [`24` A + `8` B], [`24` A + `8` B],
    [Voices], [`32`], [`32`],
    [Parts], [`16`], [`16`],
    [Sample rate], [16-bit, 39 kHz], [16-bit, 39 kHz],
    [Product ID], [`0C`], [`0C`],
  ),
  caption: [The 2 machines side by side],
) <tab-machines>

The UltraProteus carries the sample sets of the *Proteus 1* (pop and rock), *Proteus 2* (orchestral) and *Proteus
3* (world), plus the *Proformance* grand piano and its own waveforms. The Morpheus carries its own set, built around
choirs, synthetic pads, Moog-style basses and drum kits. The 2 ROMs overlap on the synthetic waveforms, which are
generated rather than sampled; the 2 sampled sets are distinct. Part IV measures that overlap.

== The preset model

Everything in the protocol is built around the *preset*:

- A *preset* is a complete sound, carried by 1 SysEx object of 278 words.
- A *layer* is half of a preset: 1 waveform, 1 filter and their settings, 35 words. Every preset holds exactly 2
  layers, called *primary* and *secondary*.
- A *waveform* is 1 entry of the sample ROM: an index and a name. It is not a SysEx object, and no sample ever
  travels over MIDI.
- A *filter* is 1 entry of the Z-plane filter table, referenced by an ID. The filter settings of a layer are its
  type, its Morph, its Freq Track and its Transform 2.
- A *hyperpreset* is a set of 16 zones, each one referencing a preset by number, with its own key range, volume
  and tuning.
- A *midimap* is the multitimbral setup: 16 channels with their preset, bank, volume and controllers, plus 2
  effects (A and B).
- A *bank* is a group of 128 presets or hyperpresets: RAM, ROM, card, and the hyper variants.

#caveat[
  *E-mu calls a waveform an “instrument”.* The `QWLIST` request is the *Instrument List*, the preset field is
  `LayerInstrument`, and the manual prints an *INSTRUMENTS* list. This guide keeps the usual term *waveform* and quotes
  E-mu's word only when it names one of their identifiers.
]

The 2 machines number their waveforms differently, and that single difference drives the whole porting chapter:

- On the *Morpheus*, the SysEx index of a waveform is `0x700 + printed number`, and `0x700` means *None*.
- On the *UltraProteus*, the SysEx index is `(romset << 8) + index`, with romsets 9 and 10, and no formula links
  it to the printed number. `0x900` means *None*.

#cref(<chap-waves>) gives both tables and the measured indices. #cref(<chap-mapping>) gives the correspondence.

== The shared protocol

The common part is large enough to state it once for both units:

- The *message*: `F0 18 0C dd cc … F7`, with the same E-mu manufacturer ID and the same product ID.
- The *word encoding*: every value is a signed 14-bit word on 2 MIDI bytes, LSB first.
- The *preset layout*: the same 278 offsets, from the 12-character name to the second layer.
- The *checksum*: the sum of the data bytes modulo 128.
- The *patchcord numbers*: the sources and destinations of the modulation matrix.
- The *filter table*: the 198 entries of the Morpheus exist at the same indices in the UltraProteus.
- The *midimap word offsets* and the *effect type IDs*.

The differences sit in 3 places:

- The *waveform ROM*: 242 waveforms against 470, with different names and different indices.
- The *filter count*: the UltraProteus adds 91 filters above ID 407, which the Morpheus ignores.
- The *preset and hyperpreset counts*, which follow the card and bank organisation of each unit.

A consequence worth stating early: a Morpheus preset sent as-is to an UltraProteus is a valid message with valid
words. The unit accepts the message and stores the words. Each layer then points at an index of romset 7, a range
that the UltraProteus does not carry, so the 2 layers play the wrong waveform or fall silent. Part IV replaces those
2 words.

== The MorphEdit editor

*MorphEdit* is the Windows editor of the 2 machines, written by *P.J.A. White*. The first version dates from 1994.
It reads the waveform and filter lists of the connected unit and edits the current preset, hyperpreset or midimap
through the parameter path of #cref(<chap-editing>).

#figure(
  image("assets/morphedit.jpg", width: 84%),
  caption: [MorphEdit, on the Current preset page #footnote[Screenshot: amazona.de.]],
) <fig-morphedit>

The program and its source are available at
#link("https://github.com/SaintFlipper/morphedit")[github.com/SaintFlipper/morphedit], with the 32-bit
executable, its 2 DLLs, its font, its user manual and the C source.

MorphEdit carries no waveform correspondence: a Morpheus preset sent through it to an UltraProteus keeps its
Morpheus waveform numbers, which the conversion of Part IV replaces.

== Conventions

A *byte* is written as 2 hexadecimal digits in a code font: `F0`, `7F`, `12`. A field of several bytes keeps its
spaces: `00 20 08`.

The protocol counts in *words*, not in bytes. A *word* is 1 parameter, stored on 2 MIDI bytes. Word offset `n`
starts at byte `8 + 2n` of the message:

- The *word offset* is the one the tables of Part II use, from `0` to `277` for a preset.
- The *byte offset* is relative to `F0`. The first word of data sits at byte offset `8`.

A *parameter number* is the address of the `QPARAM`/`PARAM` commands. It is not a word offset: #cref(<chap-editing>)
gives the 5 address ranges and the conversion.

A value is written in decimal when the instrument shows it as a number, and in hexadecimal when it is the encoded
byte. A signed value always carries its sign.

== Disclaimer

This document is *not* an official E-mu documentation. *E-mu*, *Morpheus*, *UltraProteus*, *Proteus*, *Z-plane*
and *Proformance* are trademarks of their respective owners.

Parts of this document were generated with the help of AI agents. Although the author has reviewed and tested the
information, it may contain errors, omissions or misinterpretations, including in field offsets, sizes, value
ranges or checksum rules.

*Use this information at your own risk.* Sending incorrect or malformed data to a synthesizer through SysEx can
overwrite its presets, put the unit in an unexpected state, or in the worst case damage the hardware. The author
accepts no responsibility for data loss, malfunction or damage to any device resulting from the use of the
information contained in this document. Back up the RAM of the unit before sending anything to it, and test a
single preset before sending a bank.
