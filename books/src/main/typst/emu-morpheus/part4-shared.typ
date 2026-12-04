#import "../common/settings.typ": *
#import "lib.typ": *

#part("From the Morpheus to the UltraProteus")

#chapter("What the 2 machines share", l: "chap-shared")

The UltraProteus is the successor of the Morpheus, and E-mu kept the protocol intact. A Morpheus preset is a valid
UltraProteus message: same header, same 278 words, same checksum, same filter IDs. The machines differ on the sample
ROM, and that difference touches 2 words of a preset.

== Identical, field by field

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Element*], [*Status*]),
    [Message], [Identical: `F0 18 0C dd 01 vv ll mm`, 566 bytes],
    [Product ID], [Identical: `0C`, shared by the 2 machines],
    [Word encoding], [Identical: signed 14-bit words, LSB first],
    [Preset layout], [Identical: the same 278 offsets],
    [Name], [Identical: 12 words, 1 character each],
    [Layers], [Identical: 35 words each, primary at 208, secondary at 243],
    [Filters], [Identical: the 198 entries of the Morpheus exist at the same IDs],
    [Patchcords], [Identical: the same sources and destinations],
    [LFOs], [Identical: 5 words each at the same offsets],
    [Function generators], [Identical: amount and 8 segments of 6 words],
    [Aux Env], [Identical: 7 words at 201],
    [Checksum], [Identical: sum of the data bytes modulo 128],
    [Midimaps], [Identical: 360 words, same effects and type IDs],
    [Program maps, tuning], [Identical: 128 words, 263-byte messages],
  ),
  caption: [What the 2 machines share],
) <tab-shared>

The shared part covers 276 of the 278 words of a preset; the other 2 hold the waveform of each layer. A preset
references its output bus and its samples rather than carrying them, so the only data that depends on the machine
is the waveform index of each layer.

== The 2 words that differ

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Word*], [*Layer*], [*Field*], [*Range*]),
    [`208`], [Primary], [Waveform], [Morpheus `0x701` to `0x7F2`, UltraProteus `0x901` to `0xAD7`],
    [`243`], [Secondary], [Waveform], [Same 2 ranges],
  ),
  caption: [The 2 words that a conversion rewrites],
) <tab-differing-words>

The waveform field is a 14-bit word like the others, so the conversion replaces a word by a word. The 14-bit encoding
is the same on both sides, and the checksum is recomputed once at the end.

The filter words at 236 and 271 need no work: the filter table of the Morpheus, 198 entries, is the first 198
entries of the UltraProteus table, name for name and index for index. #cref(<chap-filters>) proves it.

== The effect of a raw transfer

A Morpheus preset sent as-is to an UltraProteus stays a valid message: the unit reads the same header, the same 278
words and a valid checksum. The 2 words that carry the waveform hold indices between `0x701` and `0x7F2`, a range
outside the 2 romsets of the UltraProteus, which start at `0x901`. Each layer then names an index that the
UltraProteus ROM does not define.

The rest of the preset stays usable. The envelopes, the patchcords, the LFOs, the function generators and the
filters are read as they are, and the front panel shows the name of the preset. A converted preset keeps all of
that and replaces the 2 indices.

== The conversion in 1 sentence

A conversion reads the name of the Morpheus waveform of each layer, looks up the UltraProteus waveform chosen for it,
writes its index in words 208 and 243, and recomputes the checksum. #cref(<chap-mapping>) gives the table of the
242 pairs, and #cref(<chap-converting>) the procedure and its checks.

#caveat[
  *The conversion is approximate by nature.* The 2 ROMs share the synthetic waveforms, but most sampled
  instruments exist on 1 machine only. A Morpheus choir becomes an UltraProteus choir of another sample, an
  acoustic piano becomes the Proformance grand, a drum kit becomes the closest standard kit. The result keeps the
  programming of the preset, not its exact timbre.
]
