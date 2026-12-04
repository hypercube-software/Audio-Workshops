#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Program maps and tuning", l: "chap-maps")

Two small objects complete the memory: 4 *program change maps* and 1 *tuning table*. Both are 128-word arrays
carried in a 263-byte message, and neither carries a checksum.

== Program change maps

A program change map rewrites the program numbers that arrive on the basic channel. The unit holds 4 maps, and the
current midimap selects 1 of them with its word 332.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Map*], [*Request*], [*Answer*], [*Content*]),
    [`0` to `3`], [`QPMAP`], [`PMAP`], [128 program numbers],
  ),
  caption: [The program change maps],
)

Each of the 128 entries is a 14-bit word holding a program number from `0` to `639`. Entry `n` gives the program
that a program change `n` selects. The map acts on bank 0 only, so a program change on a channel whose default bank
is 1, 2, 3 or 4 reaches the bank directly.

The message is 263 bytes: 6 header bytes, 256 bytes of words, `F7`. The answer begins with the map number `m` and
reads its 128 entries straight after it.

== The tuning table

The unit holds 6 tunings, selected per preset by the *Tune Table* word (offset 17) and globally for the basic
channel:

- *Equal*
- *Just C*
- *Vallotti*
- *19-Tone*
- *Gamelan*
- *User*

Only the *User* tuning is writable. The UltraProteus holds 1 user table, and the `QTUNE` request takes the table
number, which is `0` there. The 5 other tunings are fixed in ROM.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Table*], [*Request*], [*Answer*], [*Content*]),
    [`0` only], [`QTUNE`], [`TUNE`], [128 tune values],
  ),
  caption: [The tuning table],
)

The answer is 263 bytes: 6 header bytes, 256 bytes of 128 words, `F7`. Each word is 1 tune value, in the 14-bit
encoding of #cref(<chap-encodings>). The table is the same size as a program map, and the 2 command pairs follow the
same pattern.

#caveat[
  The protocol carries 1 user table on the UltraProteus. A tuning saved from another machine, or a second user
  tuning, overwrites the first. Save the current user table before restoring another one, or the tuning of the
  unit is lost with no copy in RAM.
]
