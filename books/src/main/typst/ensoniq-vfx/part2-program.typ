#import "../common/settings.typ": *
#import "lib.typ": *

#part("Programs, presets and multisets")

#chapter("Program layout", l: "chap-program")

A program is the complete sound of 1 voice chain repeated 6 times, plus the settings shared by the voices. It
holds 530 logical bytes: 6 voice blocks of 83 bytes, then 32 global bytes.

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Block*], [*Offsets*], [*Size*]),
    [Voice 1], [`0` to `82`], [83],
    [Voice 2], [`83` to `165`], [83],
    [Voice 3], [`166` to `248`], [83],
    [Voice 4], [`249` to `331`], [83],
    [Voice 5], [`332` to `414`], [83],
    [Voice 6], [`415` to `497`], [83],
    [Global], [`498` to `529`], [32],
  ),
  caption: [The blocks of a program],
) <tab-program-blocks>

#figure(
  frame(
    table(
      columns: (1fr,) * 6,
      stroke: 0.5pt,
      align: center + horizon,
      table.cell(fill: l_gray)[F0],
      table.cell(fill: l_gray)[0F],
      table.cell(fill: l_gray)[05],
      table.cell(fill: l_gray)[00],
      table.cell(fill: l_gray)[ch],
      table.cell(fill: l_gray)[02],
      table.cell(colspan: 6, fill: l_blue)[voice 1, 83 bytes],
      table.cell(colspan: 6, fill: l_blue)[voice 2, 83 bytes],
      table.cell(colspan: 6, fill: l_blue)[voices 3 and 4, 166 bytes],
      table.cell(colspan: 6, fill: l_orange)[voices 5 and 6, 166 bytes],
      table.cell(colspan: 6, fill: l_green)[globals, 32 bytes],
      table.cell(fill: l_gray)[F7],
    ),
    (l_gray, [header]),
    (l_blue, [voices 1 to 4]),
    (l_orange, [voices 5 and 6, or the pitch table]),
    (l_green, [global settings]),
  ),
  caption: [A program message],
  kind: image,
) <fig-program-frame>

The voice model repeats every 83 bytes. #cref(<chap-voice>) gives its offsets, and #cref(<chap-globals>) the 32
bytes that follow it.

== The custom pitch table

The byte `513` holds the switch of the custom pitch table in its low nibble. When the switch is `1`, the blocks
of voices 5 and 6, at offsets `332` to `497`, are replaced by a *pitch table*. The rest of the program, voices 1
to 4 and the globals, keeps its usual layout.

The pitch table holds 88 records of 14 bits, 1 per key from A0 to C8:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Part*], [*Field*], [*Role*]),
    [1], [MIDI key, 7 bits], [The key that the record tunes],
    [2], [Fine tuning, 7 bits], [The tuning of that key],
  ),
  caption: [A record of the pitch table],
) <tab-pitch-record>

The 88 records replace the whole of the 2 voice blocks, at offsets `332` to `497`. A 14-bit value combines the
MIDI key and its fine tuning as 2 fields of 7 bits.

== The byte order

The decoded bytes of a *program* keep their order, without mirror. This is the difference with the *preset* blocks
of #cref(<chap-preset>), whose decoded bytes are mirrored bit by bit.
