#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI Protocol", l: "chap-frames")

The TG-500 exchanges Yamaha SysEx messages, and they all follow the same shape. The byte after the
manufacturer ID carries the command and the device number. The rest of the message carries the
content of the command: the parameters of a table, the header and the data of a bulk, or a sample.

#figure(
  frame(
    bytefield(
      bpr: 48,
      byte-ruler(6),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[cn],
      bytes(1, fill: l_green)[…],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and device number]),
    (l_green, [command content]),
    (l_purple, [checksum, present in a bulk only]),
  ),
  caption: [The shape of a SysEx message],
)

== The device number

The *device number* is the SysEx address of the instrument, from 0 to 15.

The setup bulk (#cref(<chap-setup>)) sets it: `0` = off, `1` to `16` = the 16 devices, `17` = all.
The setting decides which device number the instrument accepts: *off* disables the SysEx transmission
and reception, whereas *all* accepts every device number.

The device number is not a MIDI channel. It selects which instrument answers on a cable that carries
several machines; a channel message never carries one.

== Commands

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Command*], [*Code*], [*Role*]),
    [`CMD_PARAM`], [`1n 29`], [Write 1 parameter of a table],
    [`CMD_BULK`], [`0n 7A`], [Carry a complete block, as a write or as an answer],
    [`CMD_REQUEST`], [`2n 7A`], [Ask for a block],
    [`CMD_MASTER`], [`1n 04`], [Set the master tuning],
    [`CMD_SWITCH`], [`10 29`], [Emulate a front-panel button],
    [`CMD_SDS`], [`7E`], [Transfer a sample],
    [`MSG_ACTIVE`], [`FE`], [Signal the end of a session],
  ),
  caption: [The commands and their codes],
)

The byte `29` is the model ID of the TG-500; `7A` marks CMD_BULK and CMD_REQUEST.

The device number `n` runs from 0 to 15. CMD_PARAM and CMD_SWITCH share the model ID, and the table
byte of CMD_SWITCH separates them. CMD_SWITCH uses the fixed device number 0.

== CMD_PARAM

#figure(
  frame(
    bytefield(
      bpr: 88,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_green)[29],
      bytes(1, fill: l_orange)[TT],
      bytes(1, fill: l_red)[s],
      bytes(2, fill: l_purple)[param],
      bytes(2, fill: l_purple)[value],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and device number]),
    (l_green, [model ID]),
    (l_orange, [table]),
    (l_red, [sub-group]),
    (l_purple, [param and value, 14 bits each]),
  ),
  caption: [CMD_PARAM],
)

The *table* byte selects the object, the *sub-group* selects the part, the layer, the key or the
program, and the parameter is a 14-bit value.

#encoding-figure(
  "00000001010101",
  (7, 7),
  value-label: [*85*],
  caption: [A 14-bit value and its 2 MIDI bytes],
)

The parameter address follows the same rule. The tables give it in decimal: the filter cutoff
frequency is parameter 139, written `01 0B` on the wire, not `00 8B` (`8B` is not a 7-bit MIDI data
byte). Values use the same split; for instance 46 is `00 2E`.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Table*], [*Code*], [*Object*]),
    [Multi], table.cell(fill: l_orange)[`00`], [The multi common and its 16 instruments],
    [Performance], table.cell(fill: l_orange)[`01`], [The performance common and its 4 layers],
    [Voice], table.cell(fill: l_orange)[`02`], [The voice in the edit buffer],
    [Drum voice], table.cell(fill: l_orange)[`03`], [The drum voice in the edit buffer],
    [Setup], table.cell(fill: l_orange)[`04`], [The setup],
    [Program change table], table.cell(fill: l_orange)[`07`], [The 128 entries of the table],
    [CMD_SWITCH], table.cell(fill: l_orange)[`08`], [The 12 front-panel buttons],
  ),
  caption: [CMD_PARAM tables (TT)],
)

CMD_PARAM carries no checksum and receives no answer.

== CMD_MASTER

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
      bytes(1, fill: l_green)[04],
      bytes(1, fill: l_orange)[40],
      bytes(1, fill: l_purple)[vv],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and device number]),
    (l_green, [CMD_MASTER sub-ID]),
    (l_orange, [fixed]),
    (l_purple, [value 0–127]),
  ),
  caption: [CMD_MASTER],
)

CMD_MASTER is 7 bytes. For device 1, the centre value 64 is written `F0 43 10 04 40 40 F7`.

== CMD_BULK

#figure(
  frame(
    bytefield(
      bpr: 280,
      byte-ruler(35),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[0n]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(2, fill: l_green)[size],
      bytes(1, fill: l_red)[#vlabel[4C]],
      bytes(1, fill: l_red)[#vlabel[4D]],
      bytes(1, fill: l_red)[#vlabel[20]],
      bytes(1, fill: l_red)[#vlabel[20]],
      bytes(6, fill: l_red)[name…],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[tt]],
      bytes(1, fill: l_purple)[#vlabel[mm]],
      bytes(1, fill: l_yellow)[#vlabel[…]],
      bytes(1, fill: l_gray)[#vlabel[cs]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [command and device number]),
    (l_orange, [bulk marker]),
    (l_green, [size of the block, 14 bits]),
    (l_red, [identifier LM and the 6-character block name]),
    (l_payload, [14 reserved bytes, always zero]),
    (l_purple, [memory type and memory number]),
    (l_yellow, [data]),
  ),
  caption: [CMD_BULK],
)

The header is 32 bytes: the 6 fixed bytes, the 10-character identifier, the 14 reserved bytes and the
2 bytes of the memory. The data follow, then the checksum and the SysEx end.

The *size* counts the bytes from the identifier to the last data byte, without the checksum and
without `F7`:

```text
size = 10 (LM + name) + 14 (reserved) + 2 (tt + mm) + L = 26 + L
```

The complete message counts `size + 8` bytes. For a `0065VC` block of 206 data bytes, the size is 232
and the message 240 bytes.

== CMD_REQUEST

CMD_REQUEST carries the same header, without the size field, and no checksum.

#figure(
  frame(
    bytefield(
      bpr: 248,
      byte-ruler(31),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[2n]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(10, fill: l_red)[LM  0065VC],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[tt]],
      bytes(1, fill: l_purple)[#vlabel[mm]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [command and device number]),
    (l_orange, [bulk marker]),
    (l_red, [identifier and name]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [memory type and memory number]),
  ),
  caption: [CMD_REQUEST],
)

CMD_REQUEST is 31 bytes. The byte that would carry the data in CMD_BULK is the SysEx end.

== The checksum

The checksum covers the bytes from the identifier to the last data byte:

```text
s        = sum(data bytes) & 0x7F
checksum = (0x80 - s) & 0x7F
```

The header, the size and the checksum itself are outside the sum. A block is valid when
`(sum + checksum) & 0x7F` is 0.

For a real `0065VC` block of 206 bytes, the sum of the 232 covered bytes is `0x15D0`, reduced to
`0x50`: `checksum = (0x80 - 0x50) & 0x7F = 0x30`.

The instrument emits a valid checksum but does not reject a block whose checksum is wrong. A sender
computes the correct checksum for interoperability.

== MSG_ACTIVE

The instrument receives `FE`. When no MIDI message arrives for about 300 ms, the receive buffer is
flushed and the notes still active are cut.

== Channel messages

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Message*], [*Received*], [*Range or note*]),
    [Note Off `8n`], [Yes], [C-2 to G8],
    [Note On `9n`], [Yes], [Velocity 0–127],
    [Poly After Touch `An`], [Yes], [E0 to G6, when the poly after touch switch is on],
    [Control Change `Bn`], [Yes], [All 128 numbers, when the control change switch is on],
    [Program Change `Cn`], [Yes], [0–127, according to the program change switch],
    [Channel After Touch `Dn`], [Yes], [—],
    [Pitch Bend `En`], [Yes], [MSB only, 7 bits],
  ),
  caption: [The channel messages],
)

Every Control Change number reaches the instrument. The setup bulk (#cref(<chap-setup>)) assigns 1
number to the volume and 1 to each of MIDI Control 1 to 4. The table gives the numbers with a fixed
role.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*CC*], [*Role*]),
    [0], [Bank Select MSB],
    [32], [Bank Select LSB],
    [10], [Pan],
    [16 and 17], [Effect Control 1 and 2],
    [64], [Sustain],
    [Any number], [Volume and MIDI Control 1–4, assigned in the setup bulk],
  ),
  caption: [The controllers with a fixed role],
)

