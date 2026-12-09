#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Complete messages", l: "chap-examples")

The messages of this chapter use device number `0`: the byte `10` in a parameter change and the byte
`00` in a bulk. The device number of the instrument replaces the `0` in the same position.

== Effect balance

The effect balance of the voice takes the value 64, in group `00`, subtype *ST* = `02`, at address `00 02`,
sub-address `01 7F`.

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
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_orange)[26],
      bytes(1, fill: l_green)[00],
      bytes(1, fill: l_green)[02],
      bytes(1, fill: l_green)[00],
      bytes(2, fill: l_purple)[00 02],
      bytes(2, fill: l_purple)[01 7F],
      bytes(2, fill: l_red)[00 40],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device 0]),
    (l_orange, [parameter change]),
    (l_green, [group 00, subtype 02, element 0]),
    (l_purple, [address, sub-address]),
    (l_red, [value 64]),
  ),
  caption: [Effect balance at 64],
)

== Switch remote

The switch code `06` selects the VOICE switch.

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_orange)[26],
      bytes(1, fill: l_green)[07],
      bytes(1, fill: l_red)[06],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device 0]),
    (l_orange, [parameter change]),
    (l_green, [07 switch remote]),
    (l_red, [switch 06, VOICE]),
  ),
  caption: [Switch remote for VOICE],
)

== Vector mode

The mode `1` selects LEVEL.

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_orange)[26],
      bytes(1, fill: l_green)[08],
      bytes(1, fill: l_red)[01],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device 0]),
    (l_orange, [parameter change]),
    (l_green, [08 vector mode]),
    (l_red, [mode 1, LEVEL]),
  ),
  caption: [Vector mode LEVEL],
)

== Requests

#figure(
  frame(
    bytefield(
      bpr: 120,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[22],
      bytes(1, fill: l_orange)[7E],
      bytes(10, fill: l_yellow)[#ident("LM  0012VC")],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device 2]),
    (l_orange, [bulk command]),
    (l_yellow, [identifier]),
  ),
  caption: [Bulk request #ident("LM  0012VC") for the 64 voices],
)

The other types replace the last 2 identifier bytes.

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*BULKDMP*], [*Answer*]),
    [#ident("LM  0012VC")], [1 message of 16 sub-blocks],
    [#ident("LM  0012VE")], [1 message of 587 data bytes],
    [#ident("LM  0012MU")], [1 message of 3328 data bytes],
    [#ident("LM  0012ME")], [1 message of 208 data bytes],
    [#ident("LM  0012SY")], [1 message of 9 data bytes],
  ),
  caption: [The 5 requestable dumps],
)

== Voice dump

A `BULKDMP` #ident("LM  0012VE") carries the 587 data bytes of 1 voice. Its payload size is 597, the 10 identifier bytes
included, and its checksum closes the block.

#figure(
  frame(
    bytefield(
      bpr: 160,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11], 144, [12], 152, [13],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[04 55],
      bytes(10, fill: l_yellow)[#ident("LM  0012VE")],
      bytes(2, fill: l_payload)[data…],
      bytes(1, fill: l_purple)[ck],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device 0]),
    (l_orange, [bulk command]),
    (l_green, [payload size 597]),
    (l_yellow, [identifier]),
    (l_payload, [587 packed bytes]),
    (l_purple, [checksum]),
  ),
  caption: [A #ident("LM  0012VE") voice],
)

== 64 voices

The first sub-block of a `BULKDMP` #ident("LM  0012VC") carries the identifier, 2348 data bytes and a payload size of
2358. The 15 following sub-blocks carry 2348 data bytes and a payload size of 2348, without
identifier.

#figure(
  frame(
    bytefield(
      bpr: 152,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11], 144, [12],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[12 36],
      bytes(10, fill: l_yellow)[#ident("LM  0012VC")],
      bytes(2, fill: l_payload)[data…],
      bytes(1, fill: l_purple)[ck],
    ),
    (l_gray, [F0, 43 Yamaha]),
    (l_blue, [device 0]),
    (l_orange, [bulk command]),
    (l_green, [payload size 2358]),
    (l_yellow, [identifier]),
    (l_payload, [2348 packed bytes, 4 voices]),
    (l_purple, [checksum]),
  ),
  caption: [The first sub-block of a `BULKDMP` #ident("LM  0012VC")],
)

Each following sub-block starts with the 2 bytes `12 2C`, the payload size, then the 2348 data bytes
and its checksum. The message ends with 1 `F7` after the 16th sub-block's checksum.

== Multi and system dumps

#figure(
  frame(
    bytefield(
      bpr: 160,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11], 144, [12], 152, [13],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[01 5A],
      bytes(10, fill: l_yellow)[#ident("LM  0012ME")],
      bytes(2, fill: l_payload)[data…],
      bytes(1, fill: l_purple)[ck],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device 0]),
    (l_orange, [bulk command]),
    (l_green, [payload size 218]),
    (l_yellow, [identifier]),
    (l_payload, [208 packed bytes]),
    (l_purple, [checksum]),
  ),
  caption: [A #ident("LM  0012ME") multi],
)

#figure(
  frame(
    bytefield(
      bpr: 160,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11], 144, [12], 152, [13],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[1A 0A],
      bytes(10, fill: l_yellow)[#ident("LM  0012MU")],
      bytes(2, fill: l_payload)[data…],
      bytes(1, fill: l_purple)[ck],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device 0]),
    (l_orange, [bulk command]),
    (l_green, [payload size 3338]),
    (l_yellow, [identifier]),
    (l_payload, [3328 packed bytes, 16 multis]),
    (l_purple, [checksum]),
  ),
  caption: [A `BULKDMP` #ident("LM  0012MU") of 16 multis],
)

#figure(
  frame(
    bytefield(
      bpr: 160,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11], 144, [12], 152, [13],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 13],
      bytes(10, fill: l_yellow)[#ident("LM  0012SY")],
      bytes(2, fill: l_payload)[data…],
      bytes(1, fill: l_purple)[ck],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device 0]),
    (l_orange, [bulk command]),
    (l_green, [payload size 19]),
    (l_yellow, [identifier]),
    (l_payload, [9 bytes]),
    (l_purple, [checksum]),
  ),
  caption: [A #ident("LM  0012SY") system block],
)
