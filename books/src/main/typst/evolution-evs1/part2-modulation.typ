#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Modulation", l: "chap-modulation")

The modulation routing of a sound has 4 slots. Each slot names 1 destination node and carries the depth of 5
modulation sources, plus a key break point.

#kfigure(
    ptable(
        columns: (auto, auto, auto, 1fr),
        head([*Field*], [*`oo`*], [*Dump*], [*Content*]),
        [Destinations], [`4E` to `51`], [`58` to `5B`],
          [Destination node of each slot, `0-15`],
        [Key break], [`52` to `55`], [`5C` to `5F`],
          [Break note of each slot, `24-102`],
        [Key depth], [`56` to `59`], [`60` to `63`],
          [Depth of the key source, signed `-127` to `+127`],
        [Velocity depth], [`5A` to `5D`], [`64` to `67`],
          [Depth of the velocity source, signed `-127` to `+127`],
        [Aftertouch depth], [`5E` to `61`], [`68` to `6B`],
          [Depth of the aftertouch source, signed `-127` to `+127`],
        [Controller depth], [`62` to `65`], [`6C` to `6F`],
          [Depth of the controller source, signed `-127` to `+127`],
        [Mod wheel depth], [`66` to `69`], [`70` to `73`],
          [Depth of the modulation wheel source, signed `-127` to `+127`],
    ),
    caption: [The 7 fields of the 4 modulation slots],
)

Every field holds 4 bytes, 1 per slot. Slot 0 uses the first byte of each field, slot 3 the last one: slot `s` reads
the parameter offset `0x4E + s` for the destination, `0x52 + s` for the key break, then `0x56 + s`, `0x5A + s`,
`0x5E + s`, `0x62 + s` and `0x66 + s` for the 5 depths.

== The depths

A depth is a signed byte from `-127` to `+127`, stored in two's complement: `0x00` is a depth of 0, `0x7F` the
maximum in 1 direction and `0x81` the maximum in the other. A depth of 0 gives no modulation.

The *key depth* modulates the destination by the note number, and the *key break* is the note at which that
modulation changes sign. A break of `60` is the middle C.

The *velocity*, *aftertouch*, *controller* and *mod wheel* depths follow the same sign rule. The controller source
uses the control change number of the *Controller Change* utility field (offset `0x00`), described in
#cref(<chap-utility>).

== The destination

A destination is a node number from `0` to `15`. #cref(<chap-nodes>) describes the node set of a sound and the
algorithm that combines the nodes.

A bank enables the sources it uses with its *modulation sources* field. The field is part of the group, not of the
sound, so 2 banks can play the same sound with different sources active; #cref(<chap-groups>) gives its 6 bits.
