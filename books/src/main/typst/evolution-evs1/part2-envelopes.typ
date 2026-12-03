#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Envelopes", l: "chap-envelopes")

A sound carries 4 envelopes of 16 bytes. Each envelope shapes 2 modulation nodes: a node number selects the target,
and a depth sets how far the envelope moves it.

#kfigure(
    ptable(
        columns: (auto, auto, auto),
        head([*Envelope*], [*`oo`*], [*Dump offset*]),
        [Env1], [`00` to `0F`], [`0A` to `19`],
        [Env2], [`10` to `1F`], [`1A` to `29`],
        [Env3], [`20` to `2F`], [`2A` to `39`],
        [Env4], [`30` to `3F`], [`3A` to `49`],
    ),
    caption: [The 4 envelopes of a sound],
)

== The 16 bytes of 1 envelope

The table gives the fields of Env1; the other 3 envelopes repeat the same layout, shifted by `0x10`.

#figure(
    ptable(
        columns: (auto, auto, auto, auto, 1fr),
        head([*`oo`*], [*Dump*], [*Size*], [*Field*], [*Values*]),
        [`00`], [`0A`], [1], [Step 1 rate], [bit 7 sustain, bits 6-0 rate `0-127`],
        [`01`], [`0B`], [1], [Step 1 level], [bit 7 end of envelope, bits 6-0 level `0-127`],
        [`02`], [`0C`], [1], [Step 2 rate], [`0-127`],
        [`03`], [`0D`], [1], [Step 2 level], [`0-127`],
        [`04`], [`0E`], [1], [Step 3 rate], [`0-127`],
        [`05`], [`0F`], [1], [Step 3 level], [`0-127`],
        [`06`], [`10`], [1], [Step 4 rate], [`0-127`],
        [`07`], [`11`], [1], [Step 4 level], [`0-127`],
        [`08`], [`12`], [1], [Step 5 rate], [`0-127`],
        [`09`], [`13`], [1], [Step 5 level], [`0-127`],
        [`0A`], [`14`], [1], [Step 6 rate], [`0-127`],
        [`0B`], [`15`], [1], [Step 6 level], [`0-127`],
        [`0C`], [`16`], [1], [Node 1], [`0-15`],
        [`0D`], [`17`], [1], [Depth 1], [`0-127`],
        [`0E`], [`18`], [1], [Node 2], [`0-15`],
        [`0F`], [`19`], [1], [Depth 2], [`0-127`],
    ),
    caption: [The 16 bytes of Env1],
)

An envelope runs through 6 rate and level pairs. The first pair carries the 2 flags: bit 7 of the rate holds the
sustain stage, and bit 7 of the level marks the end of the envelope. The 5 following pairs carry a rate and a level on
the same `0-127` range.

== The 2 flags

The 2 flags sit on the first step:

#kfigure(
    ptable(
        columns: (auto, auto, 1fr),
        head([*Byte*], [*Bit*], [*Meaning*]),
        [Step 1 rate], [7], [The step holds the sustain stage],
        [Step 1 rate], [6-0], [Rate of the step, `0-127`],
        [Step 1 level], [7], [The step is the last one of the envelope],
        [Step 1 level], [6-0], [Level of the step, `0-127`],
    ),
    caption: [The flags of the first step],
)

The rate sets the time the envelope takes to reach the level of the step. A sustain step holds its level while the
key is down; the step marked as the last one closes the envelope.

== The 2 nodes

The last 4 bytes of an envelope name 2 modulation nodes and give their depth:

- *Node 1* and *depth 1* are the first target.
- *Node 2* and *depth 2* are the second target.

A node number runs from `0` to `15`; #cref(<chap-nodes>) describes the node set of a sound. A depth runs from `0` to
`127` and gives the amount by which the envelope moves its node.
