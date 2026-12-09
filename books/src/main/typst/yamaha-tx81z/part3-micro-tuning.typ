#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Micro-tuning", l: "chap-micro-tuning")

The TX-81z corrects the pitch of each key with 2 tables. The octave table holds 12 keys and repeats
over the keyboard; the full-keyboard table holds 128 keys and covers the whole range. Each table is a
separate bulk block.

== The octave table

The octave table holds 12 keys, from C to B, on 24 bytes. It travels with the header `LM  MCRTE0`.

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
      bytes(2, fill: l_green)[00 22],
      bytes(10, fill: l_red)[LM  MCRTE0],
      bytes(24, fill: l_payload)[12 × 2 bytes],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [block format with an ASCII header]),
    (l_green, [size 34, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [12 keys of 2 bytes]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The octave micro-tuning bulk],
)

== The full-keyboard table

The full-keyboard table holds 128 keys, from C-2 to G8, on 256 bytes. It travels with the header
`LM  MCRTE1`.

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
      bytes(10, fill: l_red)[LM  MCRTE1],
      bytes(256, fill: l_payload)[128 × 2 bytes],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [block format with an ASCII header]),
    (l_green, [size 266, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [128 keys of 2 bytes]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The full-keyboard micro-tuning bulk],
)

== The value of a key

A key is a 14-bit value on 2 bytes, high bits first. The high byte runs from 13 to 108 and the low
byte from 0 to 63.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Byte*], [*Field*]),
    [0], [Value, high bits (`MSB`), 13–108],
    [1], [Value, low bits (`LSB`), 0–63],
  ),
  caption: [The 2 bytes of a key],
)


The fine tuning scale of the manual is `0` to `+31`, then `−31` to `−1`, encoded 0 to 32 and 33 to 63
in the low byte. The instrument stores the 2 bytes as sent and does not remap the fine value.

== Parameter change

The 2 tables are written by a parameter change with subgroup `00`, a parameter number of 125 for the
octave table or 126 for the full-keyboard table, the key number and a 14-bit value.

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
      bytes(1, fill: l_orange)[7D],
      bytes(1, fill: l_purple)[kk],
      bytes(1, fill: l_red)[hh],
      bytes(1, fill: l_red)[ll],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_green, [group 00100, subgroup 00]),
    (l_orange, [125 octave, 126 full keyboard]),
    (l_purple, [key number]),
    (l_red, [14-bit value, high bits then low bits]),
  ),
  caption: [A micro-tuning parameter change],
)

The frame carries 9 bytes. The octave table accepts the keys 0 to 11, the full-keyboard table the
keys 0 to 127. For instance, the key 0 of the octave table is set to 0 by
`F0 43 10 10 7D 00 00 00 F7`.

== The 13 tables

The instrument holds 11 preset tables and 2 user tables. The *Micro Tune Table* of a PCED instrument
selects the table, from 0 to 12. A user table is written by the 2 bulks above; a preset table is
read-only.
