#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Effects", l: "chap-effects")

The TG-500 has 2 *effect stages*, driven by 2 DSPs. Each effect stage selects 1 of 90 effect types and
holds 8 parameters whose meanings depend on that effect type.

The effect settings travel inside 4 blocks: the *voice*, the *drum voice*, the *performance* and the
*multi*. They occupy the start of each block. CMD_PARAM writes 1 effect parameter, whereas CMD_BULK
and CMD_REQUEST carry the whole block, effect part included. The instrument has no separate effect
block. This chapter gives the enumerations the 4 blocks share:

- The effect mode.
- The 91 effect types.
- The 24 slot orderings that give the slot of each parameter.
- The clamp and the stored maximum.

The chapter of each block gives the bytes around them.

== Dynamic assignment: the slots <sec-dyn>

*An effect type has up to 8 parameters*, and their names change with the effect type: "Rev. Time", "High"
and "Diffusion" for a reverb, "Mod. Freq", "Mod. Depth" and "FB Gain" for a flanger. The block must
hold those values at the same offsets whatever the effect type. Yamaha gives the effect part 8 fixed
positions, the *slots*, and lets the effect type decide which parameter each slot receives. This is a
*dynamic assignment*. It is not as complicated as it seems but... buckle up!

A *slot* is 1 byte of the block, at a fixed offset; the 8 slots of an effect stage are not contiguous.
CMD_BULK carries the byte at that offset, after the header. CMD_PARAM carries the parameter address
10–17 or 20–27.

The canonical order is the CMD_PARAM order. The table gives the addresses of p1 to p8 for each effect
stage:

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Parameter*], [*Effect stage 1*], [*Effect stage 2*]),
    [p1], [10], [20],
    [p2], [11], [21],
    [p3], [12], [22],
    [p4], [13], [23],
    [p5], [14], [24],
    [p6], [15], [25],
    [p7], [16], [26],
    [p8], [17], [27],
  ),
  caption: [The canonical order of the 8 parameters],
)

The owner's manual lists the parameters in that order. The crazy thing is that in the bulk, the same
8 values sit in the 8 slots, in a different order! The canonical order is not the only one: there is
more than one permutation! We are going to call this a *slot ordering*.

#figure(
  image("assets/slot-ordering-jackie-chan.png", width: 45%),
  caption: [The slot ordering concept],
)

*The slot ordering changes with the effect type.* The parameter at address 11 is p2 for both effect types. It
is "High" for Effect type 01, *Rev. Hall 1*, and "Mod. Depth" for Effect type 81, *Flanger and Flanger*. The reverb
stores it in slot 2, whereas the flanger stores it in slot 5: the same CMD_PARAM address does not give
the same slot.

There are *24 slot orderings* for the 90 effect types, O01 to O24, and
#sref(<sec-slots>, [The effect parameters]) lists them with the slot offsets. They do not follow the
effect families: they follow the slot order, so a reverb and a delay can share an ordering.

Thankfully, the slot ordering of the effect type applies to both stages: they use the same ordering.

For instance, Effect type 81, *Flanger and Flanger*, belongs to slot ordering *O02*. Its 8 parameters are 2
flangers, each with "Mod. Freq", "Mod. Depth", "Mod. Delay" and "FB Gain". Its slot ordering is
`1 5 2 6 3 7 4 8`.

== The effect in the bulk

The effect part occupies the bytes 0 to 72 of each block. The *voice*, the *drum voice*, the
*performance* and the *multi* share the same layout:

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, 0x30, 0x40),
      bytes(1, fill: l_gray)[—],
      bytes(1, fill: l_orange)[mode],
      bytes(1, fill: l_red)[t1],
      bytes(1, fill: l_red)[t2],
      bytes(6, fill: l_purple)[controls],
      bytes(3, fill: l_gray)[ ],
      bytes(1, fill: l_blue)[1],
      bytes(2, fill: l_gray)[ ],
      bytes(1, fill: l_gray)[ ],
      bytes(1, fill: l_blue)[2],
      bytes(3, fill: l_gray)[ ],
      bytes(1, fill: l_blue)[3],
      bytes(3, fill: l_gray)[ ],
      bytes(1, fill: l_blue)[4],
      bytes(1, fill: l_gray)[ ],
      bytes(1, fill: l_blue)[5],
      bytes(1, fill: l_gray)[ ],
      bytes(1, fill: l_blue)[6],
      bytes(1, fill: l_gray)[ ],
      bytes(1, fill: l_blue)[7],
      bytes(1, fill: l_gray)[ ],
      bytes(1, fill: l_blue)[8],
      bytes(2, fill: l_yellow)[level A B],
      bytes(3, fill: l_gray)[ ],
      bytes(1, fill: l_green)[1],
      bytes(3, fill: l_gray)[ ],
      bytes(1, fill: l_green)[2],
      bytes(3, fill: l_gray)[ ],
      bytes(1, fill: l_green)[3],
      bytes(3, fill: l_gray)[ ],
      bytes(1, fill: l_green)[4],
      bytes(1, fill: l_gray)[ ],
      bytes(1, fill: l_green)[5],
      bytes(1, fill: l_gray)[ ],
      bytes(1, fill: l_green)[6],
      bytes(1, fill: l_gray)[ ],
      bytes(1, fill: l_green)[7],
      bytes(1, fill: l_gray)[ ],
      bytes(1, fill: l_green)[8],
      bytes(2, fill: l_yellow)[level A B],
      bytes(2, fill: l_purple)[mix],
      bytes(3, fill: l_purple)[limits],
      bytes(3, fill: l_purple)[LFO],
      bytes(3, fill: l_purple)[inserts],
      bytes(7, fill: l_gray)[ ],
    ),
    (l_orange, [effect mode]),
    (l_red, [effect types]),
    (l_blue, [effect 1 parameter slots]),
    (l_green, [effect 2 parameter slots]),
    (l_purple, [controls, mix and limits, LFO, inserts]),
    (l_yellow, [levels]),
    (l_gray, [reserved]),
  ),
  caption: [The effect part of a block],
)

Each effect stage reserves 24 bytes for its 8 slots: 1 byte per slot, with the bytes between the slots
reserved.

The 4 blocks carry the effect part in their bulk messages:

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Block*], [*Identifier*], [*Data bytes*], [*Effect part*]),
    [Voice], [`0065VC`], [206], [0–72],
    [Drum voice], [`0065DR`], [675], [0–72],
    [Performance], [`0065PF`], [256], [0–72],
    [Multi], [`0065MU`], [254], [0–72],
  ),
  caption: [The blocks that carry the effect part],
)

A CMD_REQUEST reads each block and a CMD_BULK writes it; the effect part travels with the block. The
effect part is in the common part of each block, so CMD_PARAM reaches it with the sub-group `00` and
the table of the block.

== Clamping <sec-clamping>

An effect parameter has a maximum `M`, at most 127. CMD_PARAM carries the value on 14 bits; the slot
stores it on 1 byte. A value above `M` is clamped to `M`, not rescaled:

#nonum[
  ```text
  stored = min(v, M)
  ```
]

For instance, "High" (display range 0.1 to 1.5) has `M` = 14: sending 127 stores 14.

CMD_BULK writes the byte of the slot directly. It does not clamp: the sender writes a value already
in 0 to `M`.

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Parameter*], [*Display range*], [*Stored maximum*]),
    [Density], [0–4], [4],
    [Diffusion], [0–10], [10],
    [High], [0.1–1.5], [14],
    [Rev. Time], [0.3–30.0 s], [69],
    [Mod. Freq], [0.1–40.0 Hz], [127],
    [FB Gain], [−99 to +99 %], [127],
  ),
  caption: [Examples of stored maximum],
)


The stored-to-display mapping is not documented in the MIDI data format. A tool that edits an effect
keeps the raw byte and displays the value through the table of the owner's manual.

#caveat[
  A CMD_BULK writes the bytes of the block as they are, with no validation. A malformed bulk can
  store an out-of-range value in a slot; write only values in 0 to `M`.
]


== The effect mode

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Value*], [*Mode*], [*Chain*]),
    [0], [*Off*], fx-chain(("Tone", l_gray), none, ("Output", l_gray)),
    [1], [*Serial*: effect 1 feeds effect 2],
    fx-chain(("Tone", l_gray), none, ("Effect 1", l_blue), none, ("Effect 2", l_green), none, ("Output", l_gray)),
    [2], [*Parallel*: the 2 effects run side by side], fx-parallel(),
  ),
  caption: [The effect modes],
)


Effect type 0 is *Through*: it selects no effect and marks all 8 parameters as unused.

== The 91 effect types

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Category*]),
    table.cell(fill: l_gray)[0], table.cell(fill: l_gray)[Through],
    table.cell(fill: l_blue)[1–30], table.cell(fill: l_blue)[Single],
    table.cell(fill: l_orange)[31–60], table.cell(fill: l_orange)[Cascade],
    table.cell(fill: l_purple)[61–90], table.cell(fill: l_purple)[Dual],
  ),
  caption: [The 4 categories of effects],
)


A *Single* effect type runs 1 algorithm. A *Cascade* effect type chains 2 algorithms, such as a delay
followed by a reverb. A *Dual* effect type runs 2 algorithms in parallel, such as a flanger and a
reverb.

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Value*], [*Effect*], [*Category*], [*Ordering*]),
    ..(
      (0, [Through], [Through], 0),
      (1, [Rev. Hall 1], [Single], 1),
      (2, [Rev. Hall 2], [Single], 1),
      (3, [Rev. Room 1], [Single], 1),
      (4, [Rev. Room 2], [Single], 1),
      (5, [Rev. Room 3], [Single], 1),
      (6, [Rev. Stage 1], [Single], 1),
      (7, [Rev. Stage 2], [Single], 1),
      (8, [Rev. Plate], [Single], 1),
      (9, [Rev. White Room], [Single], 1),
      (10, [Rev. Tunnel], [Single], 1),
      (11, [Rev. Canyon], [Single], 1),
      (12, [Rev. Basement], [Single], 1),
      (13, [Early Ref 1], [Single], 6),
      (14, [Early Ref 2], [Single], 6),
      (15, [Gate Rev.], [Single], 6),
      (16, [Reverse Gate], [Single], 6),
      (17, [Delay L, R], [Single], 14),
      (18, [Delay L, C, R], [Single], 1),
      (19, [Stereo Echo], [Single], 15),
      (20, [Pitch Change 1], [Single], 24),
      (21, [Pitch Change 2], [Single], 21),
      (22, [Pitch Change 3], [Single], 20),
      (23, [Aural Exciter], [Single], 12),
      (24, [EG Flanger], [Single], 4),
      (25, [EG Chorus], [Single], 4),
      (26, [EG Symphonic], [Single], 4),
      (27, [EG Phaser], [Single], 4),
      (28, [Rotary Speaker], [Single], 13),
      (29, [Ring Modulator], [Single], 22),
      (30, [Digital Filter Wah], [Single], 3),
      (31, [Delay to Reverb], [Cascade], 1),
      (32, [Echo to Reverb], [Cascade], 1),
      (33, [Flanger to Reverb], [Cascade], 1),
      (34, [Chorus to Reverb], [Cascade], 1),
      (35, [Symphonic to Reverb], [Cascade], 1),
      (36, [Phaser to Reverb], [Cascade], 1),
      (37, [Pitch to Reverb], [Cascade], 1),
      (38, [Exciter to Reverb], [Cascade], 1),
      (39, [Distortion to Reverb], [Cascade], 1),
      (40, [Pan to Reverb], [Cascade], 1),
      (41, [Flanger to Delay], [Cascade], 5),
      (42, [Chorus to Delay], [Cascade], 5),
      (43, [Symphonic to Delay], [Cascade], 18),
      (44, [Phaser to Delay], [Cascade], 5),
      (45, [Pitch to Delay], [Cascade], 3),
      (46, [Exciter to Delay], [Cascade], 10),
      (47, [Distortion to Delay], [Cascade], 3),
      (48, [Pan to Delay], [Cascade], 9),
      (49, [Distortion to Echo], [Cascade], 3),
      (50, [EQ to Reverb 1], [Cascade], 1),
      (51, [EQ to Reverb 2], [Cascade], 1),
      (52, [EQ to Early Ref], [Cascade], 1),
      (53, [EQ to Delay], [Cascade], 3),
      (54, [EQ to Echo], [Cascade], 3),
      (55, [EQ to Flanger], [Cascade], 7),
      (56, [EQ to Chorus], [Cascade], 7),
      (57, [EQ to Symphonic], [Cascade], 4),
      (58, [EQ to Phaser], [Cascade], 7),
      (59, [EQ to Pitch], [Cascade], 23),
      (60, [EQ to Pan], [Cascade], 19),
      (61, [Hall and Plate], [Dual], 1),
      (62, [Echo and Reverb], [Dual], 1),
      (63, [Flanger and Reverb], [Dual], 1),
      (64, [Chorus and Reverb], [Dual], 1),
      (65, [Symphonic and Reverb], [Dual], 11),
      (66, [Phaser and Reverb], [Dual], 1),
      (67, [Pitch and Reverb], [Dual], 1),
      (68, [Exciter and Reverb], [Dual], 1),
      (69, [Distortion and Reverb], [Dual], 1),
      (70, [Pan and Reverb], [Dual], 1),
      (71, [Delay and Reverb], [Dual], 1),
      (72, [Delay and Delay], [Dual], 16),
      (73, [Flanger and Delay], [Dual], 5),
      (74, [Chorus and Delay], [Dual], 8),
      (75, [Symphonic and Delay], [Dual], 17),
      (76, [Phaser and Delay], [Dual], 8),
      (77, [Pitch and Delay], [Dual], 3),
      (78, [Exciter and Delay], [Dual], 10),
      (79, [Distortion and Delay], [Dual], 3),
      (80, [Pan and Delay], [Dual], 9),
      (81, [Flanger and Flanger], [Dual], 2),
      (82, [Flanger and Chorus], [Dual], 2),
      (83, [Flanger and Symphonic], [Dual], 2),
      (84, [Flanger and Phaser], [Dual], 2),
      (85, [Chorus and Chorus], [Dual], 2),
      (86, [Chorus and Symphonic], [Dual], 2),
      (87, [Chorus and Phaser], [Dual], 2),
      (88, [Symphonic and Symphonic], [Dual], 2),
      (89, [Symphonic and Phaser], [Dual], 2),
      (90, [Phaser and Phaser], [Dual], 2),
    ).map(((v, name, cat, c)) => {
      let fill = cat-fill(cat)
      let label = if c == 0 { [—] } else if c < 10 { [O0#c] } else { [O#c] }
      (
        table.cell(fill: fill)[#v],
        table.cell(fill: fill)[#name],
        table.cell(fill: fill)[#cat],
        table.cell(fill: fill)[#label],
      )
    }).flatten(),
  ),
  caption: [The 91 effect types],
)
The EFFECTS appendix of the manual gives the displayed name, the range and the unit of each parameter
of an effect type. A parameter marked *QE* is editable in Quick Edit mode; the marking plays no role in
the protocol. This guide does not repeat the 90 lists.

== The effect parameters <sec-slots>

The effect part carries 41 parameters. The table gives each one: *Parameter* is the number carried by
CMD_PARAM, and *Bulk offset* is its offset in the block, carried by CMD_BULK. The offset column gives
the area of each group; the 8 values of an effect stage are not contiguous.

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*Parameter*], [*Bulk offset*], [*Content*], [*Range*]),
    [0], [`0`], [Reserved], [—],
    [1], [`1`], [Effect mode], [0–2],
    [2], [`2`], [Effect 1 type], [0–90],
    [3], [`3`], [Effect 2 type], [0–90],
    [4], [`4`], [Effect control 1 parameter], [0–31],
    [5], [`5`], [Effect control 1 additional controller], [0–124],
    [6], [`6`], [Effect control 2 parameter], [0–31],
    [7], [`7`], [Effect control 2 additional controller], [0–124],
    [8], [`8`], [Effect control 2 minimum limit], [0–100],
    [9], [`9`], [Effect control 2 maximum limit], [0–100],
    table.cell(fill: l_blue)[`10`–`17`], table.cell(fill: l_blue)[`10`–`33`], table.cell(fill: l_blue)[Effect 1 parameters, 8 values], table.cell(fill: l_blue)[0–`M`],
    [`18`–`19`], [`34`–`35`], [Effect 1 level A and level B], [0–100],
    table.cell(fill: l_green)[`20`–`27`], table.cell(fill: l_green)[`36`–`59`], table.cell(fill: l_green)[Effect 2 parameters, 8 values], table.cell(fill: l_green)[0–`M`],
    [`28`–`29`], [`60`–`61`], [Effect 2 level A and level B], [0–100],
    [`30`], [`62`], [Effect mix level], [0–100],
    [`31`], [`63`], [Effect balance, output 1], [0–100],
    [`32`], [`64`], [Effect balance, output 2], [0–100],
    [`33`], [`65`], [Effect control 1 minimum limit], [0–100],
    [`34`], [`66`], [Effect control 1 maximum limit], [0–100],
    [`35`], [`67`], [Effect LFO wave], [0–6],
    [`36`], [`68`], [Effect LFO speed], [0–99],
    [`37`], [`69`], [Effect LFO delay time], [0–99],
    [`38`], [`70`], [Effect insert 1B], [0–100],
    [`39`], [`71`], [Effect insert 2A], [0–100],
    [`40`], [`72`], [Effect insert 2B], [0–100],
  ),
  caption: [The 41 parameters of the effect part],
)

*Range* gives the values the parameter accepts. `M` is the stored maximum of the effect parameter;
#sref(<sec-clamping>, [Clamping]) explains it. The voice limits the control parameter to 0–28.

The parameters 10 to 17 and 20 to 27 are the 8 values of the 2 effect stages; the other 25 carry the
settings around the stages. An effect stage stores its 8 values in 8 slots, as stated in
#sref(<sec-dyn>, [Dynamic assignment]). The slots are fixed block offsets:

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Effect*], [*8 slot offsets in the effect part*], [*CMD_PARAM addresses*]),
    table.cell(fill: l_blue)[Effect 1], table.cell(fill: l_blue)[`13, 17, 21, 25, 27, 29, 31, 33`], table.cell(fill: l_blue)[10–17],
    table.cell(fill: l_green)[Effect 2], table.cell(fill: l_green)[`39, 43, 47, 51, 53, 55, 57, 59`], table.cell(fill: l_green)[20–27],
  ),
  caption: [The 8 slot offsets in the effect part of each effect stage],
)

Slot 1 is the first offset of the list, slot 2 the second, and so on. A slot is a byte of the block,
carried in the bulk data after the header. CMD_PARAM carries the parameter address, and the slot
ordering of the effect type gives the slot of that address.

The effect type defines 8 parameters, p1 to p8, and decides which slot receives each one. The owner's
manual groups the effect types that share a parameter list, and gives no slot order. This guide numbers the
24 slot orderings O01 to O24. The table gives the slot of p1 to p8:

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Ordering*], [*Slot of p1 to p8*], [*Types*]),
    [O01], [`1 2 3 4 5 6 7 8`], [1–12, 18, 31–40, 50–52, 61–64, 66–71],
    [O02], [`1 5 2 6 3 7 4 8`], [81–90],
    [O03], [`3 4 5 6 1 2 7 8`], [30, 45, 47, 49, 53–54, 77, 79],
    [O04], [`3 4 5 6 1 7 2 8`], [24–27, 57],
    [O05], [`1 5 2 6 3 4 7 8`], [41–42, 44, 73],
    [O06], [`5 1 6 7 2 3 4 8`], [13–16],
    [O07], [`2 3 4 5 1 6 7 8`], [55–56, 58],
    [O08], [`1 4 5 6 2 3 7 8`], [74, 76],
    [O09], [`4 1 5 6 2 3 7 8`], [48, 80],
    [O10], [`4 5 6 1 2 3 7 8`], [46, 78],
    [O11], [`1 2 0 4 5 6 7 8`], [65],
    [O12], [`1 2 3 4 0 0 0 0`], [23],
    [O13], [`1 2 3 4 5 6 7 0`], [28],
    [O14], [`1 2 3 5 4 6 7 8`], [17],
    [O15], [`1 2 5 3 4 6 7 8`], [19],
    [O16], [`1 2 5 6 3 4 7 8`], [72],
    [O17], [`1 4 0 6 2 3 7 8`], [75],
    [O18], [`1 5 0 6 3 4 7 8`], [43],
    [O19], [`2 3 4 5 6 1 7 8`], [60],
    [O20], [`2 3 4 5 6 7 1 8`], [22],
    [O21], [`3 4 1 5 6 7 2 8`], [21],
    [O22], [`4 1 2 5 3 6 7 8`], [29],
    [O23], [`4 5 6 7 1 2 3 8`], [59],
    [O24], [`5 1 2 6 3 4 7 8`], [20],
  ),
  caption: [The slot of each parameter, by slot ordering],
)

The order `1 2 3 4 5 6 7 8` puts p1 in slot 1, p2 in slot 2, and so on. The order
`1 5 2 6 3 7 4 8` puts p1 in slot 1, p2 in slot 5, p3 in slot 2, and so on. A `0` marks a parameter
that the effect type does not use: its slot is unused.

The canonical order is `10 11 12 13 14 15 16 17` for effect stage 1, and
`20 21 22 23 24 25 26 27` for effect stage 2. (Remember, this order is used by CMD_PARAM.)

For instance, Effect type 81, *Flanger and Flanger*, belongs to slot ordering *O02*. Its 8 parameters are 2 flangers,
each with "Mod. Freq", "Mod. Depth", "Mod. Delay" and "FB Gain". Its slot ordering is
`1 5 2 6 3 7 4 8`, so the 8 parameters travel in these slots:

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto, auto),
    head(
      [*Parameter*], [*O02*], [*Name*],
      table.cell(fill: l_blue)[*Effect stage 1*\ CMD_PARAM\ (canonical order)],
      table.cell(fill: l_blue)[*Effect stage 1*\ Bulk offset\ (O02 order)],
      table.cell(fill: l_green)[*Effect stage 2*\ CMD_PARAM\ (canonical order)],
      table.cell(fill: l_green)[*Effect stage 2*\ Bulk offset\ (O02 order)],
    ),
    [p1], [1], [Mod. Freq], table.cell(fill: l_blue)[10], table.cell(fill: l_blue)[13], table.cell(fill: l_green)[20], table.cell(fill: l_green)[39],
    [p2], [5], [Mod. Depth], table.cell(fill: l_blue)[11], table.cell(fill: l_blue)[27], table.cell(fill: l_green)[21], table.cell(fill: l_green)[53],
    [p3], [2], [Mod. Delay], table.cell(fill: l_blue)[12], table.cell(fill: l_blue)[17], table.cell(fill: l_green)[22], table.cell(fill: l_green)[43],
    [p4], [6], [FB Gain], table.cell(fill: l_blue)[13], table.cell(fill: l_blue)[29], table.cell(fill: l_green)[23], table.cell(fill: l_green)[55],
    [p5], [3], [Mod. Freq], table.cell(fill: l_blue)[14], table.cell(fill: l_blue)[21], table.cell(fill: l_green)[24], table.cell(fill: l_green)[47],
    [p6], [7], [Mod. Depth], table.cell(fill: l_blue)[15], table.cell(fill: l_blue)[31], table.cell(fill: l_green)[25], table.cell(fill: l_green)[57],
    [p7], [4], [Mod. Delay], table.cell(fill: l_blue)[16], table.cell(fill: l_blue)[25], table.cell(fill: l_green)[26], table.cell(fill: l_green)[51],
    [p8], [8], [FB Gain], table.cell(fill: l_blue)[17], table.cell(fill: l_blue)[33], table.cell(fill: l_green)[27], table.cell(fill: l_green)[59],
  ),
  caption: [The slots of Effect type 81],
)

The ordering depends on the effect type, not on the block: the voice, the drum voice, the
performance and the multi share it.
