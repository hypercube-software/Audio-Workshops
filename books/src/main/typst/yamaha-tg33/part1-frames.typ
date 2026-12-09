#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI Protocol", l: "chap-frames")

The TG-33 exchanges Yamaha SysEx messages. They all share 1 frame, and the frame selects 1 of
6 commands. This chapter gives the frame, the commands and the fields of each command.

== Commands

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
      bytes(1, fill: l_blue)[cn],
      bytes(1, fill: l_orange)[cc],
      bytes(2, fill: l_green)[…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [class and device number]),
    (l_orange, [command]),
    (l_green, [arguments and payload]),
  ),
  caption: [The frame of a message],
)

Every message of the TG-33 follows this frame.

- *`F0`*: start of the exclusive message.
- *`43`*: Yamaha manufacturer ID.
- *`cn`*: class `c` and device number `n`; `n` runs from `0` to `15`, and `16` addresses every
  instrument.
- *`cc`*: command byte, `26`, `7E` or `18`.
- *`…`*: arguments and payload of the command.
- *`F7`*: end of the message.

The protocol gives no short name to its commands; the names below are the mnemonics of this guide.
`Q` marks a query, and its answer drops the `Q`.

#kfigure(
  ptable(
    columns: (1.15fr, 1.35fr, 0.72fr, 0.6fr, 1.1fr, 0.95fr, 1.9fr, 0.85fr),
    head([*Command*], [*Name*], [*Class*], [*Code*], [*Checksum*], [*Size*], [*Role*], [*Answer*]),
    [`WPARAM`], [Write Parameter], [`1n`], [`26`], [no], [14 bytes], [Write 1 parameter of the voice, the multi or the system, groups `00` to `06`], [—],
    [`VMODE`], [Vector Mode], [`1n`], [`26`], [no], [7 bytes], [Select the vector mode, group `08`], [—],
    [`SWITCH`], [Switch Remote], [`1n`], [`26`], [no], [7 bytes], [Press a front-panel button remotely, group `07`], [—],
    [`BULKDMP`], [Bulk Dump], [`0n`], [`7E`], [yes], [18 bytes plus the data], [Carry a block, as a write or as an answer], [—],
    [`QBULKDMP`], [Query Bulk Dump], [`2n`], [`7E`], [no], [15 bytes], [Ask for a block], [`BULKDMP`],
    [`TEST`], [Test], [`10`], [`18`], [no], [7 bytes], [Enter the test state], [—],
  ),
  caption: [The 6 commands and their answers],
)

== The encoding of the data

Since MIDI imposes 7 bits of data on each byte of a SysEx message, the 8-bit data of the instrument
cannot travel as it stands: it must be encoded into 7-bit bytes. Manufacturers use 2 approaches.

- *Bit stream*: the 8 bits of each value are cut into a stream of 7-bit bytes, and bit 7 of every
  byte is `0`. The receiver needs a key that locates each value in the stream; the key depends on
  the manufacturer, often on the model.
- *Nibble*: each 8-bit value is expanded into 2 nibbles, and the nibbles form a stream that fills
  7-bit bytes.

The TG-33 uses the bit stream method. A position doubled in the block layout carries its value in 2
MIDI bytes, 7 bits in each. The layout marks the doubled positions, and #cref(<chap-voice>) gives it
for a voice.

#encoding-figure(
  "01001000110100",
  (7, 7),
  caption: [A 14-bit value and its 2 MIDI bytes],
)

The address, the sub-address, the value and the payload size use this pair:

- *Address*: `F1 F2`, from `00 00` to `7F 7F`. The effect type at `001` is addressed by `00 01`.
- *Sub-address*: `B1 B2`. The effect type uses `01 7F`, that is `0xFF`.
- *Value*: `V1 V2`. The effect type `05`, Delay 1, travels as `00 05`; the delay switch `80` travels
  as `01 00`.
- *Payload size*: `hh ll`. The 597 bytes of a voice travel as `04 55`.

== Checksum

A `BULKDMP` is the only command with a checksum. The message ends with 1 byte, `ck`, computed over
the 10 identifier bytes and the `N` data bytes of the block.

#align(center)[
  $ "ck" = (-(sum_("identifier") + sum_("data"))) med amp med "0x7F" $
]

The operator `& 0x7F` keeps the 7 low bits of the negated sum, so `ck` stays a SysEx byte.

The checksum covers 1 message. A `BULKDMP` #ident("LM  0012VC") carries 16 sub-blocks, each with its
own `ck`: the first covers the identifier and its 2348 data bytes, the 15 following cover their 2348
data bytes only.

For instance, the identifier #ident("LM  0012VE") sums to `0x37`. With 587 data bytes at `00`, the
sum stays `0x37`, and the checksum is `0x80 − 0x37 = 0x49`.

== WPARAM

The instrument never sends a `WPARAM`: a parameter is read back in a `BULKDMP` of its block.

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
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[26],
      bytes(1, fill: l_green)[gg],
      bytes(1, fill: l_green)[ST],
      bytes(1, fill: l_green)[b],
      bytes(2, fill: l_purple)[F1 F2],
      bytes(2, fill: l_purple)[B1 B2],
      bytes(2, fill: l_red)[V1 V2],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device number]),
    (l_orange, [command]),
    (l_green, [group, subtype, element or channel]),
    (l_purple, [address and sub-address]),
    (l_red, [14-bit value]),
  ),
  caption: [The layout of a `WPARAM`],
)

For most parameters, `V1` is `0` and `V2` alone holds the value.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offset*], [*Field*], [*Role*]),
    [`4`], [`gg`], [Group, `00` to `06`],
    [`5`], [`ST`], [Parameter subtype inside the group],
    [`6`], [`b`], [Element `0` to `3` for groups `02` and `03`; channel `0` to `15` for group
      `04`; `00` for the other groups],
    [`7` to `8`], [`F1 F2`], [Address of the parameter],
    [`9` to `10`], [`B1 B2`], [Sub-address, a field inside the parameter],
    [`11` to `12`], [`V1 V2`], [Value of the parameter],
  ),
  caption: [The fields of a `WPARAM`],
)

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Group*], [*Name*], [*Content*]),
    [`00`], [Voice common], [Configuration, effect, name, pitch bend, after touch, common EG],
    [`01`], [Voice vector], [Speeds and the 50 LEVEL and DETUNE steps],
    [`02`], [Voice element tone], [Wave, frequency, LFO, pan, level, feedback],
    [`03`], [Voice element EG], [Type, scaling, rates and levels],
    [`04`], [Multi], [Common settings and the 16 channel blocks],
    [`05`], [System], [Transpose, master tune, controller reset],
    [`06`], [System MIDI], [Device number, exclusive, program change, channels],
  ),
  caption: [The group values of `WPARAM`],
)

== VMODE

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
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[26],
      bytes(1, fill: l_green)[08],
      bytes(1, fill: l_red)[mode],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device number]),
    (l_orange, [command]),
    (l_green, [08 vector mode]),
    (l_red, [mode]),
  ),
  caption: [`VMODE`],
)

The 3 modes are in @sec-vector-modes. The mode leaves the `SY` block unchanged.

== SWITCH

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
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[26],
      bytes(1, fill: l_green)[07],
      bytes(1, fill: l_red)[CD],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device number]),
    (l_orange, [command]),
    (l_green, [07 switch remote]),
    (l_red, [switch code]),
  ),
  caption: [`SWITCH`],
)

The codes are in @sec-switch-codes.

The code `25` toggles the effect bypass; the `EF BYPASS` indicator shows the state, and a second
`SWITCH` command returns to the previous state.

== BULKDMP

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
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[hh ll],
      bytes(10, fill: l_yellow)[#ident("LM  0012VE")],
      bytes(2, fill: l_payload)[data…],
      bytes(1, fill: l_purple)[ck],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device number]),
    (l_orange, [command]),
    (l_green, [payload size]),
    (l_yellow, [10-byte identifier]),
    (l_payload, [packed data, its size depends on the type]),
    (l_purple, [checksum]),
  ),
  caption: [`BULKDMP`],
)

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offset*], [*Field*], [*Role*]),
    [`4` to `5`], [`hh ll`], [Payload size, identifier included],
    [`6` to `15`], [identifier], [10 ASCII bytes: #ident("LM  0012") or #ident("PK  2203"), then the type],
    [`16` to `16+N-1`], [data], [Packed data of the block],
    [`16+N`], [`ck`], [Checksum],
  ),
  caption: [The fields of a `BULKDMP`],
)

#figure(
  ptable(
    columns: (auto, 1fr),
    head([*BULKDMP*], [*Content*]),
    [#ident("LM  0012VC")], [64 voices in 16 sub-blocks of 4 voices],
    [#ident("LM  0012VE")], [1 voice],
    [#ident("LM  0012MU")], [16 multis],
    [#ident("LM  0012ME")], [1 multi],
    [#ident("LM  0012SY")], [System],
    [#ident("PK  2203VM")], [SY22, 4 voices per group, then an ignored multi block],
    [#ident("PK  2203AE")], [SY22, 1 voice],
  ),
  caption: [The 7 dumps],
)

#cref(<chap-bulk>) gives the payload size, the data size and the framing of each type.

== QBULKDMP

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
      bytes(1, fill: l_blue)[2n],
      bytes(1, fill: l_orange)[7E],
      bytes(10, fill: l_yellow)[#ident("LM  0012VC")],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device number]),
    (l_orange, [command]),
    (l_yellow, [10-byte identifier]),
  ),
  caption: [`QBULKDMP`],
)

The instrument answers with 1 or more `BULKDMP` messages of the requested type, under its own device
number.

== TEST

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
      bytes(1, fill: l_orange)[18],
      bytes(2, fill: l_purple)[5A 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device 0]),
    (l_orange, [command]),
    (l_purple, [constant]),
  ),
  caption: [`TEST`],
)

According to the firmware, this message sets an internal test flag. The main loop of the instrument
reads that flag, clears its working variables and calls the self-test routine. The test code writes
nothing to the voice, the multi or the system block: a dump sent after it carries the same data as
before. You can ignore it.

== Reception

A `WPARAM` reaches the voice, the multi and the system blocks only when the parameter
`EXCLUSIVE ON/OFF` is on; #cref(<chap-system-params>) gives its address and its 2 values. A `SWITCH`
presses a front-panel button of the instrument remotely, and the instrument still applies it when the
parameter is off.

During vector recording, comparison, card load or save, and bulk transmission, the incoming data is
ignored.
