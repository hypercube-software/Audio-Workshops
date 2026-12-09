#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Program change table", l: "chap-program-table")

The TX-81z does not recognise Bank Select. A program change number selects an entry of a table, and
that entry names 1 of the 184 memories. The table has 128 entries of 2 bytes, i.e. 256 bytes. It
travels with the header `LM  8976S1`.

#figure(
  frame(
    bytefield(
      bpr: 112,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[02 0A],
      bytes(10, fill: l_red)[LM  8976S1],
      bytes(256, fill: l_payload)[128 × 2 bytes],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [block format with an ASCII header]),
    (l_green, [size 266, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [128 entries of 2 bytes]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The program change table bulk],
)

== An entry

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Byte*], [*Field*], [*Range*]),
    [0], [Memory number, high bit], [0–1],
    [1], [Memory number, low bits], [0–127],
  ),
  caption: [The 2 bytes of an entry],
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

== Parameter change

An entry is written by a parameter change with subgroup `00`, the parameter number 127, the program
change number and a 14-bit value.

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
    (l_blue, [class and basic channel]),
    (l_green, [group 00100, subgroup 00]),
    (l_orange, [127, the program change table]),
    (l_purple, [program change number 0–127]),
    (l_red, [target memory, 0–183]),
  ),
  caption: [A program change table parameter change],
)

For instance, program change 0 is assigned to I1 on channel 1 by
`F0 43 10 10 7F 00 00 00 F7`.

== The 2 maps

The table has 128 entries and the instrument has 184 memories. One map cannot cover all of them, so
the instrument uses 2 maps. Only 1 map is active at a time.

The factory map covers the memories I, A, B and C: entry `n` holds the value `n`, from 0 to 127.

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


The second map covers the memories D and the performances, and keeps A25 to C32 on the entries 56 to
127.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Program change*], [*Memory*]),
    [0–31], [D1–D32],
    [32–55], [PF1–PF24],
    [56–127], [A25–C32],
  ),
  caption: [The second map],
)


The checksums of the 2 complete bulks are fixed: `05` for the factory map and `4D` for the second
map. They do not depend on the basic channel, which is outside the checksum.

== The procedure

1. Send the bulk of the map with the header `LM  8976S1`.
2. Send the desired program change on the basic channel.
3. The table is global: it is not duplicated per MIDI channel.
4. To return to the factory map, send its bulk again; a power cycle is not needed.

The table is a separate system block. It is saved and restored by its own bulk, or by a full backup
that carries the 3 blocks `S0`, `S1` and `S2`.

Writing the table requires `MLOCK` = 0 and `SYSAVL` = 1. The instrument accepts a single 274-byte
message; keep a gap between 2 messages, because the reception rate is limited, not the size.
