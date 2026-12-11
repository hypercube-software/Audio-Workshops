#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The BULKDMP command", l: "chap-bulk")

A `BULKDMP` carries a complete block or a group of blocks. The same message serves as a write and as
the answer to a `QBULKDMP`. #cref(<chap-frames>) gives the layout of the message; this chapter gives the
7 types, their sizes and their sequence.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, 1fr),
    head([*BULKDMP*], [*Data (N bytes)*], [*Payload size (10 + N)*], [*`hh ll`*], [*Message*], [*Content*]),
    [#ident("LM  0012VC")], [2348 per block], [2358 then 2348], [`12 36` / `12 2C`], [37 631], [64 voices in 16 blocks],
    [#ident("LM  0012VE")], [587], [597], [`04 55`], [605], [1 voice],
    [#ident("LM  0012MU")], [3328], [3338], [`1A 0A`], [3346], [16 multis],
    [#ident("LM  0012ME")], [208], [218], [`01 5A`], [226], [1 multi],
    [#ident("LM  0012SY")], [9], [19], [`00 13`], [27], [System],
    [#ident("PK  2203VM")], [2296 per group], [2306 then 2296], [`12 02` / `11 78`], [38 306], [SY22, 64 voices and an ignored multi],
    [#ident("PK  2203AE")], [574], [584], [`04 48`], [602], [SY22, 1 voice],
  ),
  caption: [The 7 dumps],
)

The payload size is `10 + N` for `N` data bytes, the identifier included. The size of the message is
`18 + N`, or the total of its sub-blocks for #ident("LM  0012VC") and #ident("PK  2203VM").

== How to assemble a BULKDMP

- Start with `F0 43 0n 7E`.
- Write the payload size `hh ll`, equal to `10 + N`.
- Write the 10-byte name of the type, such as `LM  0012VE`.
- Append the `N` data bytes, whose layout is in the block chapter of the object.
- Append the checksum `ck` over the name and the data, then `F7`.

== The requests

A `QBULKDMP` carries the identifier of the type, without the payload size or the checksum. The instrument answers
under its own device number, whatever the device number of the `QBULKDMP`. The 5 requestable types are
#ident("LM  0012VC"), #ident("LM  0012VE"), #ident("LM  0012MU"), #ident("LM  0012ME") and #ident("LM  0012SY"); the 2 SY22 types travel in
1 direction, from the sender to the instrument. @chap-examples gives the complete messages.

== The sequence

The instrument expects the #ident("LM  0012VC") voices as a sequence of blocks.

- Send the voices in blocks of 4 voices, 2348 data bytes per block.
- Wait at least 100 ms between 2 blocks.
- Keep the identifier on the first block and send the 15 following blocks without identifier.
- Close the message with 1 `F7` after the last checksum.

The instrument shows `Bulk Receiving` while it receives a bulk. Data sent during that time is
ignored, and so is data sent during vector recording, comparison and card load or save.

== The answer

A `QBULKDMP` is answered by a `BULKDMP` of the same type. The answer carries no service message: the
instrument does not acknowledge a `BULKDMP`, and the sender counts on the display and on the length of the
message to know that the transfer completed.
