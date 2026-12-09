#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The waveforms", l: "chap-waves")

A layer starts from a *waveform*, an entry of the sample ROM. The SysEx protocol gives the index and the name of every
waveform, and nothing more: the samples stay in ROM, and no command reads or writes them. A tool that edits a preset
manipulates the index; the sound itself is the business of the host unit.

== The Morpheus

The Morpheus holds 242 waveforms, numbered 1 to 242 in its manual. The SysEx index follows a simple rule:

#nonum[
  ```text
  index = 0x700 + printed number
  ```
]

The value `0x700` is the *None* entry: a layer with that index plays no waveform. The last waveform, number 242, is
`0x7F2`. The order of the manual is the order of the indices, so a table of names is enough to read a preset. The `QWLIST` request returns the same 242 names, abbreviated to 11 characters by the firmware.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*No*], [*Index*], [*Name*], [*Family*]),
    [0], [`0x700`], [None], [The empty layer],
    [1], [`0x701`], [DanceDrums1], [Drum kit],
    [6], [`0x706`], [Vox Choir], [Choir],
    [7], [`0x707`], [JupiterStr], [Synthetic strings],
    [34], [`0x722`], [PianoBright], [Acoustic piano],
    [49], [`0x731`], [Sawtooth], [Synthetic waveform],
    [58], [`0x73A`], [Noise], [Synthetic waveform],
    [136], [`0x788`], [Mini MOOG], [Synthetic bass],
    [156], [`0x79C`], [Ice Bell], [Synthetic bell],
    [203], [`0x7CB`], [Power Kick], [Drum],
    [242], [`0x7F2`], [CombinedHit], [Drum],
  ),
  caption: [Some waveforms of the Morpheus],
) <tab-morpheus-waves>

The 242 entries cover 8 families: drum kits and percussion, choirs and voices, orchestral strings, guitars and
basses, pianos and electric pianos, organs, synthetic waveforms, and effects. The synthetic waveforms, in the last
part of the list, are the part that the UltraProteus shares.

== The UltraProteus

The UltraProteus holds 470 waveforms, in 2 *romsets*:

- Romset 9 holds 255 waveforms, indices `0x901` to `0x9FF`.
- Romset 10 holds 215 waveforms, indices `0xA01` to `0xAD7`.

The index is `(romset << 8) + index`, and `0x900` is the *None* entry. The printed numbers of the manual run from 1
to 470 and follow the same order as the list of the `QWLIST` request, but they do not map to the indices. The 2
romsets alternate in 37 contiguous blocks, so a printed number gives no clue about its romset:

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*No*], [*Index*], [*Romset*], [*Name*], [*Family*]),
    [1], [`0x901`], [9], [StereoGrand], [Piano],
    [37], [`0x90A`], [9], [Solo Cello], [Solo strings],
    [40], [`0x912`], [9], [Pizz Basses], [Pizzicato],
    [57], [`0xA01`], [10], [Arco Basses], [Arco strings],
    [123], [`0xA0F`], [10], [Flute Vib], [Flute],
    [126], [`0xA12`], [10], [Piccolo], [Flute],
    [129], [`0xA15`], [10], [Clarinet], [Reed],
    [134], [`0xA1A`], [10], [Oboe], [Reed],
    [229], [`0xA35`], [10], [Timpani], [Percussion],
    [239], [`0xA28`], [10], [Xylophone], [Mallet],
    [370], [`0x98B`], [9], [Sawtooth], [Synthetic waveform],
    [470], [`0x9FE`], [9], [Oooohgan], [Organ waveform],
  ),
  caption: [Some waveforms of the UltraProteus],
) <tab-ultraproteus-waves>

The printed number is the one the manual shows and the front panel displays; the index is the one a preset stores.
A conversion reads the name of the Morpheus waveform, finds its counterpart in the UltraProteus list, and writes the
*index* of that counterpart. #cref(<chap-mapping>) gives the 242 pairs.

#caveat[
  *Do not compute an UltraProteus index from the printed number.* `Solo Cello` is number 37 and index `0x90A`;
  `Oboe` is number 134 and index `0xA1A`; `Oooohgan` is number 470 and index `0x9FE`. The `QWLIST` request is the only
  source of the index.
]

== Reading the list

The `QWLIST` request asks for the waveform list, and `WLIST` is the answer:

#message-figure(
  (
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("dd", l_blue), ("0F", l_orange),
      ("nl", l_payload), ("nm", l_payload), ("entry…", l_purple), ("F7", l_gray)),
    (("il", l_payload), ("im", l_payload), ("name…", l_purple, 11), ("00", l_purple)),
  ),
  labels: ([Message], [1 entry]),
  legend: (
    (l_gray, [header]), (l_blue, [device ID]), (l_orange, [command]),
    (l_payload, [count and index]), (l_purple, [name, 11 characters then a zero]),
  ),
  caption: [The waveform list answer],
)

The answer announces its count in 2 words (`nl nm`), then repeats the index and the name of every waveform. A Morpheus
answers with 242 entries, about 3.4 kB, an UltraProteus with 470, about 6.6 kB: a host reads the message until `F7`
rather than expecting a fixed length. The same request on the 2 machines tells the 2 sets apart, even though the
product ID is identical.

The 11-character name is the firmware name, not the manual name: `JupiterStr` stands for *Jupiter String*,
`Pizz Basses` for *Pizzicato Basses*. A name-based conversion compares normalised names, which removes the spaces,
the punctuation and the case.
