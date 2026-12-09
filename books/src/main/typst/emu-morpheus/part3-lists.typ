#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Lists, version and configuration", l: "chap-lists")

The unit answers 3 kinds of metadata: the name lists, the version and the configuration. None of them carries a
dump; they let a host discover what the unit holds before it reads a single preset.

== The name lists

The 4 name lists follow the same format: a count on 2 words, then the names. Each name is 12 ASCII characters
followed by a zero.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Object*], [*Request*], [*Answer*], [*Content*]),
    [Presets], [`QPLIST`], [`PLIST`], [The preset names the unit offers],
    [Hyperpresets], [`QHLIST`], [`HLIST`], [The 128 hyperpreset names],
    [Midimaps], [`QMLIST`], [`MLIST`], [The 16 midimap names],
    [Waveforms], [`QWLIST`], [`WLIST`], [The 242 or 470 waveforms, with their indices],
    [Filters], [`QFLIST`], [`FLIST`], [The 198 or 289 filters, with their transform],
  ),
  caption: [The name lists],
) <tab-lists>

The waveform list and the filter list differ from the 3 others: they carry the SysEx index of each entry, not only its
name, and a filter adds its transform code. #cref(<chap-waves>) and #cref(<chap-filters>) give those 2 formats.

The preset list answers with the presets the unit currently offers, in its internal order, and announces the count.
The request takes no bank argument, so a host reads the list as the unit presents it and maps the names onto the
banks with the table of #cref(<chap-banks>). The answer announces its count, so the message length follows the
number of entries; the host reads until `F7`.

#caveat[
  The manual prints `0F` as the answer to the preset list request in its detailed description. That is a typo: `0F` is the answer of the waveform list. The preset list answers with `13`.
]

== The effect list

The `QELIST` request asks for the effects, `ELIST` carries them. The answer describes the A effects first, then the B
effects, with this format:

#nonum[
  ```text
  wNumAEffects                   count of A effects, 2 bytes
  for every A effect:
      wID                        type ID, 2 bytes
      name                       12 ASCII characters, then a zero
      wNumParams                 count, 2 bytes
      for every parameter:
          name                   11 ASCII characters, then a zero
          wMin                    minimum, 2 bytes
          wMax                    maximum, 2 bytes
          wDef                    default, 2 bytes
  wNumBEffects                   count of B effects, 2 bytes
  for every B effect:
      …                          same format as an A effect
  ```
]

A measured unit reports 24 A effects and 8 B effects. The type IDs of the effects are the ones a midimap stores at
words 333 and 344; the names and the parameter ranges let a host label them. The 2 machines share the effect
engine, so the same ID names the same algorithm on both.

== Version

The `QVERSION` request asks for the OS revision and `VERSION` answers:

#message-figure(
  (
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("dd", l_blue), ("0B", l_orange),
      ("02", l_payload), ("r1", l_purple), ("r2", l_purple), ("r3", l_purple), ("F7", l_gray)),
  ),
  legend: (
    (l_gray, [header]), (l_blue, [device ID]), (l_orange, [command]),
    (l_payload, [product code]), (l_purple, [revision bytes]),
  ),
  caption: [The version answer],
)

The byte `02` is the code of the Morpheus and the UltraProteus family. The 3 revision bytes give the version, for
instance `02 00` for a 2.00 OS. The message is 10 bytes.

== Configuration

The `QCONFIG` request asks for the counts, `CONFIG` answers with 10 fields:

#message-figure(
  (
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("dd", l_blue), ("0D", l_orange),
      ("…", l_payload), ("F7", l_gray)),
  ),
  legend: (
    (l_gray, [header]), (l_blue, [device ID]), (l_orange, [command]),
    (l_payload, [the 10 counts, on 2 bytes each]),
  ),
  caption: [The configuration answer],
)

A measured UltraProteus answers 24 bytes:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Field*], [*Value*], [*Meaning*]),
    [`wNumPresets`], [`256`], [128 RAM and 128 ROM presets],
    [`bSetRankA`], [`9`], [First romset of waveforms],
    [`wNumInstrsRankA`], [`255`], [Waveforms in romset 9],
    [`bSetRankB`], [`10`], [Second romset of waveforms],
    [`wNumInstrsRankB`], [`215`], [Waveforms in romset 10],
    [`wNumHyperpresets`], [`128`], [RAM hyperpresets],
    [`wNumFilters`], [`289`], [Filter entries, null filter included],
    [`wNumMidimaps`], [`16`], [Midimaps],
    [`wNumAEffects`], [`24`], [A effect types],
    [`wNumBEffects`], [`8`], [B effect types],
  ),
  caption: [Configuration of the UltraProteus],
) <tab-config>

The same fields answer on the Morpheus with its own counts: 242 waveforms in 1 romset, 198 filter entries, 128
hyperpresets and 16 midimaps. The `QCONFIG` request is the quickest way for a host to know which machine it is talking to,
since the product ID is shared.
