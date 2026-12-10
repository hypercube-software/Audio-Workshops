#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Program change table", l: "chap-program-table")

The instrument selects its memories by program change: a program change number names an entry of a
table, and that entry holds 1 of the 184 memories. The table has 128 entries of 2 bytes, i.e. 256
bytes. It travels with the header `LM  8976S1`.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, none, 0x110),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[02 0A],
      bytes(10, fill: l_red)[#"LM  8976S1"],
      bytes(48, fill: l_payload)[… 256 bytes …],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
      bytes(14)[ ],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [memory block format with an ASCII header]),
    (l_green, [size 266, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [128 entries of 2 bytes]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The program change table bulk],
)

== An entry

An entry is an 8-bit number, carried on 2 MIDI bytes: each byte keeps bit 7 at 0. The first byte
holds the most significant bit, the second the 7 other bits.

#encoding-figure(
  "10110111",
  (1, 7),
  value-label: [*183*],
  caption: [A memory number and its 2 MIDI bytes],
)

The value is `MSB << 7 | NUMBER`, i.e. 0 to 183. The mapping is:

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Memory*]),
    [0–31], [I1–I32, user voices],
    [32–63], [A1–A32],
    [64–95], [B1–B32],
    [96–127], [C1–C32],
    [128–159], [D1–D32],
    [160–183], [PF1–PF24, performances],
  ),
  caption: [The target memories],
)


The manual prints 128–160 and 161–184; the 184 memories run from 0 to 183, and this guide follows that
count.

== `CMD_PARAM`

`CMD_PARAM` writes an entry with subgroup `00`, the parameter number 127, the program change number and a 14-bit value.

#figure(
  frame(
    bytefield(
      bpr: 72,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_green)[10],
      bytes(1, fill: l_orange)[7F],
      bytes(1, fill: l_purple)[kk],
      bytes(1, fill: l_red)[hh],
      bytes(1, fill: l_red)[ll],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_green, [group 00100, subgroup 00]),
    (l_orange, [127, the program change table]),
    (l_purple, [program change number 0–127]),
    (l_red, [target memory, 0–183]),
  ),
  caption: [`CMD_PARAM` for the program change table],
)

For instance, program change 0 is assigned to I1 on channel 0 by
`F0 43 10 10 7F 00 00 00 F7`.

== The factory map

The table has 128 entries and the instrument has 184 memories: 1 map cannot reach them all, and the
table holds 1 map at a time. No command selects a map: the bulk that the instrument receives becomes
the table.

The factory map covers the memories I, A, B and C: entry `n` holds the value `n`, from 0 to 127. It
reaches no memory of the D bank and no performance.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Program change*], [*Memory*]),
    [0–31], [I1–I32],
    [32–63], [A1–A32],
    [64–95], [B1–B32],
    [96–127], [C1–C32],
  ),
  caption: [The factory map],
)

A host that needs the D bank or the performances writes another map with the bulk `LM  8976S1`;
the entries that it gives to those memories are taken from I, A, B and C.

The complete bulk of the factory map holds the fixed checksum `05`, which does not depend on the
basic channel, outside the sum.

== The procedure

1. Send the map as a bulk with the header `LM  8976S1`.
2. Send the desired program change on the basic channel.
3. The table is global: it is not duplicated per MIDI channel.
4. To return to the factory map, send its bulk again.

The table is a separate system block. It is saved and restored by its own bulk, or by a full backup
that carries the 3 memory blocks `S0`, `S1` and `S2`.

Writing the table requires `MLOCK` = 0 and `SYSAVL` = 1. The instrument accepts a single 274-byte
message; keep a gap between 2 messages, because the reception rate is limited, not the size.
