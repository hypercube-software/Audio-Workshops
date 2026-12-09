#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The Z-plane filters", l: "chap-filters")

A layer selects its filter with a single word, the *Filter Type*. That word is an ID in the filter table of the
host unit. The table is not in the manual; the `QFLIST` request returns it, and it is the same table on both machines.

== The filter list

The `QFLIST` request asks for the list, and `FLIST` is the answer:

#message-figure(
  (
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("dd", l_blue), ("57", l_orange),
      ("nl", l_payload), ("nm", l_payload), ("entry…", l_purple), ("F7", l_gray)),
    (("il", l_payload), ("im", l_payload), ("name…", l_purple, 11), ("00", l_purple),
      ("tl", l_orange), ("tm", l_orange)),
  ),
  labels: ([Message], [1 entry]),
  legend: (
    (l_gray, [header]), (l_blue, [device ID]), (l_orange, [command and transform code]),
    (l_payload, [count and ID]), (l_purple, [name, 11 characters then a zero]),
  ),
  caption: [The filter list answer],
)

The UltraProteus answers with 289 entries: the *null filter* at ID `0`, then 288 filters with IDs from 162 to 536.
The Morpheus answers with 198 entries: the null filter and 197 filters with IDs from 162 to 407. The first 198
entries are identical on the 2 machines, name for name and index for index. The UltraProteus adds 91 filters above
ID 407, which the Morpheus does not have.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*ID*], [*Name*], [*Transform*], [*Character*]),
    [`0`], [null filter], [`0`], [No filter],
    [`162`], [LPFlange.4], [`1`], [Low-pass with flanger],
    [`165`], [CubeFlanger], [`3`], [Flanger],
    [`184`], [VowelSpace], [`3`], [Vowel formant],
    [`193`], [Vocal Cube], [`3`], [Vowel formant],
    [`213`], [MdQ 4PoleLP], [`3`], [4-pole low-pass],
    [`219`], [Low Past.4], [`1`], [Low-pass],
    [`228`], [One Peak], [`3`], [Peaking equaliser],
    [`233`], [APass.4], [`1`], [All-pass],
    [`268`], [ShakuFilter], [`3`], [Wind instrument],
    [`270`], [Piano 1], [`3`], [Piano body],
    [`318`], [Be Ye.4], [`1`], [Vowel],
    [`396`], [Tam], [`3`], [Tam-tam],
    [`403`], [ApDistB6.4], [`5`], [Distortion],
    [`407`], [TubeJam.4], [`5`], [Distortion],
    [`420`], [Tracker], [`3`], [UltraProteus only],
    [`530`], [VowelSpace2], [`3`], [UltraProteus only],
    [`536`], [Mellotron.4], [`1`], [UltraProteus only],
  ),
  caption: [Some entries of the filter list],
) <tab-filters>

The names are the firmware names, abbreviated to 11 characters: the trailing `.4` is part of the name, not a
version.

== The transform

The *transform* word tells how the filter interpolates between its frames:

- 2 frames use *Filter Morph* alone.
- 4 frames add *Filter Freq Track*, which follows the note number.
- 6 and 8 frames add *Filter Transform 2*, the second transform of the filter.

The code in the list runs from `0` to `5`; `0` is the null filter. Many filters only use Morph and key tracking;
the presence of Transform 2 in a preset is harmless for those, since they ignore the word.

== Why the table is shared

The 198 common entries match exactly: the name at ID `162` is `LPFlange.4` on both machines, the name at ID `407`
is `TubeJam.4` on both, and every entry in between matches. A Morpheus preset that stores filter ID `213` selects
`MdQ 4PoleLP` on the Morpheus and the same `MdQ 4PoleLP` on the UltraProteus.

The consequence is direct for a conversion: the filter word of a layer, at offset `+28`, is copied as-is. There is
no filter mapping to build, no transform to recompute and no risk of a wrong filter family. The UltraProteus only
adds choices that a Morpheus preset never names.

#caveat[
  The identity covers the 198 entries that the Morpheus lists. A filter ID above 407 has no meaning on the
  Morpheus: a preset built on the UltraProteus with 1 of the 91 extra filters points outside the Morpheus table
  when it reaches that machine. The conversion described in Part IV goes the other way, so it stays inside the
  shared range.
]
