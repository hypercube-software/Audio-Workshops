#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Modulation", l: "chap-modulation")

The modulation matrix occupies `0xF9` to `0x159`: a slot selector, 16 mod slots and 4 FX mod slots.

== The mod matrix

The mod matrix has 16 slots. The selector at `0xF9` names the slot that the panel edits; it is an index from `00` to
`0F`, while the depth is a separate field. Each slot is 4 bytes, at `0xFA + 4(n - 1)` for slot `n`: slot 1 starts at
`0xFA` and slot 16 at `0x136`. The table gives the fields inside one slot.

#figure(
  ptable(
    columns: (auto, auto, 1fr, 1fr),
    head([*Offset in the slot*], [*Size*], [*Field*], [*Meaning*]),
    [`00`], [1], [Source 1], [See @sec-mod-sources],
    [`01`], [1], [Source 2], [See @sec-mod-sources],
    [`02`], [1], [Depth], [−64 to +63, `40` is 0],
    [`03`], [1], [Destination], [See @sec-mod-destinations],
  ),
  caption: [The fields of a mod matrix slot],
)

The 2 source fields select from the list of @sec-mod-sources. The destination selects from @sec-mod-destinations. The
depth is a bipolar value: `40` is 0, `00` is −64 and `7F` is +63. A slot with source `00` (*Direct*) takes its value
from the depth field itself.

== The FX mod matrix

The effect section has its own matrix, with 4 slots at `0x13A + 4(n - 1)`: slot 1 starts at `0x13A` and slot 4 at
`0x146`. Each slot has the same 4 bytes as the main matrix.

The FX mod sources are a subset of the mod sources: @sec-fx-mod-sources gives the 17 values. The FX destinations are
the parameters of the distortion, the chorus, the delay and the reverb: @sec-fx-mod-destinations gives the 24 values.

The 4 slots at `0x14A` to `0x159` have the same shape, with source, source, depth and destination. Their source and
destination mappings belong to the reserved area of the format. A tool that copies a patch preserves them; a tool that
creates a patch writes zero to the 2 source fields and `40` to the depth.

