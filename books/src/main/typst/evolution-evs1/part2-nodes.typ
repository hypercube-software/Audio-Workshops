#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Nodes and algorithm", l: "chap-nodes")

The last 22 parameter bytes of a sound select an algorithm, transpose the sound and set the nodes that the envelopes,
the LFOs and the modulation routing drive.

#kfigure(
    ptable(
        columns: (auto, auto, auto, auto, 1fr),
        head([*`oo`*], [*Dump*], [*Size*], [*Field*], [*Values*]),
        [`6A`], [`74`], [1], [Algorithm], [`0-27`],
        [`6B`], [`75`], [1], [Transpose], [signed `-24` to `+24` semitones],
        [`6C` to `7F`], [`76` to `89`], [20], [Node parameters], [10 pairs of 2 bytes],
    ),
    caption: [The algorithm, the transpose and the node parameters],
)

== The algorithm

The algorithm field is an index into a table of 28 descriptors stored in the ROM of the instrument: it selects how
the nodes are combined. The descriptors are fixed, and no block of the protocol carries a micro-instruction, so a
sound selects 1 of the 28 and changes nothing inside it.

#caveat[
    *Keep the algorithm field between `0` and `27`.* The instrument does not check the value against the table. A
    value of `28` or more loads a descriptor outside the table, and the 8 banks stay silent or noisy until a value
    from `0` to `27` is written back.
]

== The transpose

The transpose is a signed byte from `-24` to `+24` semitones, stored in two's complement: `0x00` transposes by 0,
`0x18` by `+24` and `0xE8` by `-24`.

== The node parameters

The 20 remaining bytes form 10 pairs, and each pair holds 2 values of 1 node:

#figure(
    ptable(
        columns: (auto, auto, auto, 1fr),
        head([*Pair*], [*`oo`*], [*Dump*], [*Content*]),
        [`0` to `3`], [`6C` to `73`], [`76` to `7D`],
          [Osc1 to Osc4: value 1 detune (signed), value 2 detone around `0x40`],
        [`4` to `7`], [`74` to `7B`], [`7E` to `85`],
          [Amp1 to Amp4: value 1 level, value 2 `00` or `FF`],
        [`8` to `9`], [`7C` to `7F`], [`86` to `89`],
          [2 more nodes, their role follows the algorithm: value 1 level or wave number, value 2 `00` or `FF`],
    ),
    caption: [The 10 node pairs],
)

The editor names the nodes of a sound:

- *Osc1* to *Osc4* carry a *Detune* and a *Detone*.
- The amplifier nodes carry a *Level*.
- The waveselect nodes carry a wave number.
- The first 8 pairs hold the 4 oscillators, then the 4 amplifiers, in that order.

A value reads as follows:

- A *detone* turns around `0x40`, its centre: `0x34` is −12, `0x47` is +7.
- A *detune* is a signed byte around 0: `0x03` is +3, `0xFD` is −3.
- The second byte of an amplifier or node pair reads `00` or `FF`, which marks the node as used or unused.

#caveat[
    - The last 2 pairs change role with the algorithm.
    - A waveselect node takes a wave number; a feedback or an output node takes a level.
    - A host that edits a node writes its pair, then reads the sound back to check the result.
]
